package com.gringotts.transform

import cats.effect.IO
import cats.implicits.*
import com.gringotts.common.Configuration
import com.gringotts.common.SimpleFileAbstraction
import com.gringotts.common.exceptions.ExtractionException
import com.gringotts.common.exceptions.InvalidContentException
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Path
import java.time.LocalDate

import InvalidContentException.*

object Transformer:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  object Fields:
    val Credit = "Credit"
    val Debit = "Debit"
    val udf = "UDF"

  def transform(
      input: Map[Path, Either[ExtractionException, String]],
      config: Configuration,
  ): IO[TransformResult] =
    for
      inputContents <- validInputContentsFrom(input)
      vaultIdToAmount <- IO.pure(aggregated(inputContents))
      _ <- logger.info(s"Marked ${vaultIdToAmount.size} vault(s) to be visited")
    yield TransformResult(
      SimpleFileAbstraction.summaryFile(vaultIdToAmount, LocalDate.now),
      vaultIdToAmount
        .map(SimpleFileAbstraction.workOrderContent(_, LocalDate.now, config))
        .toList,
    )

  private def validInputContentsFrom(
      input: Map[Path, Either[ExtractionException, String]],
  ): IO[List[(Path, (Int, BigDecimal))]] =
    input.toList.flatTraverse {
      case (path, Right(content)) =>
        validated(content) match
          case Left(exc) =>
            logger
              .warn(genericValidationFailure(path.toString, exc.getMessage))
              .as(List.empty)
          case Right(result) =>
            IO.pure(List(path -> result))
      case _ => IO.pure(List.empty)
    }

  def validated(input: String): Either[InvalidContentException, (Int, BigDecimal)] =
    val csv = input.linesIterator.filterNot(_.isBlank).toArray
    for
      _ <- Either.cond(csv.length == 2, (), InvalidContentException(Not2rows))
      header = csv(0).split(",")
      values = csv(1).split(",")
      _ <- Either.cond(
        header.length == values.length,
        (),
        InvalidContentException(HeaderAndContentFields),
      )
      debitAmount <- validatedDebitAmount(header, values)
      creditAmount <- validatedCreditAmount(header, values)
      vaultId <- validatedUdf(header, values)
    yield (vaultId, creditAmount - debitAmount)

  private def validatedDebitAmount(
      header: Array[String],
      values: Array[String],
  ): Either[InvalidContentException, BigDecimal] =
    val indexOfDebit = header.indexOf(Fields.Debit)

    for
      _ <- eitherFromIndexCheck(indexOfDebit, NoDebit)
      minusAmount <- Either
        .catchOnly[NumberFormatException](BigDecimal(values(indexOfDebit)))
        .leftMap(_ => InvalidContentException(InvalidDebit))
    yield minusAmount

  private def validatedCreditAmount(
      header: Array[String],
      values: Array[String],
  ): Either[InvalidContentException, BigDecimal] =
    val indexOfCredit = header.indexOf(Fields.Credit)

    for
      _ <- eitherFromIndexCheck(indexOfCredit, NoCredit)
      plusAmount <- Either
        .catchOnly[NumberFormatException](BigDecimal(values(indexOfCredit)))
        .leftMap(_ => InvalidContentException(InvalidCredit))
    yield plusAmount

  private def validatedUdf(header: Array[String], values: Array[String]): Either[InvalidContentException, Int] =
    val indexOfUdf = header.indexOf(Fields.udf)

    for
      _ <- eitherFromIndexCheck(indexOfUdf, NoUdf)
      udf <- values(indexOfUdf).toIntOption.toRight(
        InvalidContentException(InvalidUdf),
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
