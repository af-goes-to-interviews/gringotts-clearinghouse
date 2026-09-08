package com.gringotts.transform

import cats.effect.IO
import cats.implicits.*
import com.gringotts.common.Configuration
import com.gringotts.common.SimpleFileAbstraction
import com.gringotts.common.Transformation.ExceptionMessages
import com.gringotts.common.Transformation.Fields
import com.gringotts.common.Transformation.Patterns
import com.gringotts.common.exceptions.ExtractionException
import com.gringotts.common.exceptions.InvalidContentException
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Path
import java.time.LocalDate

object Transformer:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  def transform(
      input: Map[Path, Either[ExtractionException, String]],
      config: Configuration,
  ): IO[TransformResult] =
    for
      inputContents <- validInputContentsFrom(input)
      vaultIdToAmount <- IO.pure(aggregated(inputContents))
      _ <- logger.info(s"Marked ${vaultIdToAmount.size} vault(s) to be visited")
    yield TransformResult(
      summaryFile(vaultIdToAmount, LocalDate.now),
      workOrders(vaultIdToAmount, LocalDate.now, config),
    )

  private def validInputContentsFrom(
      input: Map[Path, Either[ExtractionException, String]],
  ): IO[List[(Path, (Int, BigDecimal))]] =
    input.toList.flatTraverse {
      case (path, Right(content)) =>
        validated(content) match
          case Left(exc) =>
            logger
              .warn(ExceptionMessages.genericValidationFailure(path.toString, exc.getMessage))
              .as(List.empty)
          case Right(result) =>
            IO.pure(List(path -> result))
      case _ => IO.pure(List.empty)
    }

  def validated(input: String): Either[InvalidContentException, (Int, BigDecimal)] =
    val csv = input.linesIterator.filterNot(_.isBlank).toArray
    for
      _ <- Either.cond(csv.length == 2, (), InvalidContentException(ExceptionMessages.not2rows))
      header = csv(0).split(",")
      values = csv(1).split(",")
      _ <- Either.cond(
        header.length == values.length,
        (),
        InvalidContentException(ExceptionMessages.headerAndContentFields),
      )
      debitAmount <- validatedDebitAmount(header, values)
      creditAmount <- validatedCreditAmount(header, values)
      vaultId <- validatedUdf(header, values)
    yield (vaultId, creditAmount - debitAmount)

  private def validatedDebitAmount(
      header: Array[String],
      values: Array[String],
  ): Either[InvalidContentException, BigDecimal] =
    val indexOfDebit = header.indexOf(Fields.debit)

    for
      _ <- eitherFromIndexCheck(indexOfDebit, ExceptionMessages.noDebit)
      minusAmount <- Either
        .catchOnly[NumberFormatException](BigDecimal(values(indexOfDebit)))
        .leftMap(_ => InvalidContentException(ExceptionMessages.invalidDebit))
    yield minusAmount

  private def validatedCreditAmount(
      header: Array[String],
      values: Array[String],
  ): Either[InvalidContentException, BigDecimal] =
    val indexOfCredit = header.indexOf(Fields.credit)

    for
      _ <- eitherFromIndexCheck(indexOfCredit, ExceptionMessages.noCredit)
      plusAmount <- Either
        .catchOnly[NumberFormatException](BigDecimal(values(indexOfCredit)))
        .leftMap(_ => InvalidContentException(ExceptionMessages.invalidCredit))
    yield plusAmount

  private def validatedUdf(header: Array[String], values: Array[String]): Either[InvalidContentException, Int] =
    val indexOfUdf = header.indexOf(Fields.udf)

    for
      _ <- eitherFromIndexCheck(indexOfUdf, ExceptionMessages.noUdf)
      udf <- values(indexOfUdf).toIntOption.toRight(
        InvalidContentException(ExceptionMessages.invalidUdf),
      )
    yield udf

  private def eitherFromIndexCheck(index: Int, msg: String) =
    Either.cond(index > -1, (), InvalidContentException(msg))

  def aggregated(inputFiles: List[(Path, (Int, BigDecimal))]): Map[Int, BigDecimal] =
    inputFiles
      .map:
        case (_, (vaultId, amount)) => vaultId -> amount
      .groupBy(_._1) // vaultId
      .view
      .mapValues(_.map(_._2).sum)
      .filterNot(_._2 == 0)
      .toMap

  private def summaryFile(
      vaultIdToAmount: Map[Int, BigDecimal],
      today: LocalDate,
  ): SimpleFileAbstraction =
    SimpleFileAbstraction(
      Patterns.summaryFileNamePattern(today),
      Patterns.summaryFileContentPattern(
        vaultIdToAmount.size,
        vaultIdToAmount.keySet.toList.sorted.reverse.mkString("\n"),
      ),
    )

  private def workOrders(
      vaultIdToAmount: Map[Int, BigDecimal],
      today: LocalDate,
      config: Configuration,
  ): List[SimpleFileAbstraction] =
    vaultIdToAmount
      .map(thing => workOrderContent(thing, today, config))
      .toList

  private def workOrderContent(
      transactionDetails: (Int, BigDecimal),
      today: LocalDate,
      config: Configuration,
  ): SimpleFileAbstraction =
    val (vaultId, amount) = transactionDetails

    SimpleFileAbstraction(
      Patterns.outputFileNamePattern(today, vaultId),
      (if amount < 0 then config.workOrderSubtractTemplate
       else config.workOrderAddTemplate)
        .replace(Patterns.keyAmount, amount.abs.toString)
        .replace(Patterns.keyVaultId, vaultId.toString),
    )
