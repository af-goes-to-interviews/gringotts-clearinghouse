package com.gringotts.transform

import cats.effect.IO
import cats.implicits.*
import com.gringotts.common.Configuration
import com.gringotts.common.ExtractedInputFile
import com.gringotts.common.SimpleFileAbstraction
import com.gringotts.common.State
import com.gringotts.common.exceptions.InvalidContentException
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path

import InvalidContentException.*

object Transformer:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  object Fields:
    val Credit = "Credit"
    val Debit = "Debit"
    val udf = "UDF"

  private case class InputFilesSegregation(
      valid: List[(Path, (Int, BigDecimal))],
      failed: List[Path],
  )

  def transform(state: State, config: Configuration, input: List[ExtractedInputFile]): IO[TransformResult] =
    for
      segregation <- validInputContentsFrom(input)
      (inputContents, failed) = (segregation.valid, segregation.failed)
      _ <- maybeMoveToFailed(state, failed)
      vaultIdToAmount <- IO.pure(aggregated(inputContents))
      _ <- logger.info(s"Found ${vaultIdToAmount.size} vault(s) that need to be visited")
    yield TransformResult(
      SimpleFileAbstraction.summaryFile(vaultIdToAmount, state.formattedStartDate),
      vaultIdToAmount
        .map(SimpleFileAbstraction.workOrderContent(_, state.formattedStartDate, config))
        .toList,
    )

  private def maybeMoveToFailed(state: State, failed: List[Path]): IO[Unit] =
    if failed.isEmpty then IO.unit
    else
      for
        _ <- logger.warn(s"${failed.size} input files could not be used; they will be moved to ${state.failedDir}")
        _ <- failed.traverse_ { path =>
          IO.blocking:
            Files.move(path, state.failedDir.resolve(path.getFileName))
        }
        _ <- logger.info(s"${failed.size} input files have been moved to ${state.failedDir}")
      yield ()

  private def validInputContentsFrom(input: List[ExtractedInputFile]): IO[InputFilesSegregation] =
    val (extractionFailures, toValidate) = input.partitionMap:
      case ExtractedInputFile(path, Right(content)) => Right(path -> content)
      case ExtractedInputFile(path, Left(exc))      => Left(path)

    toValidate.foldLeft(IO.pure(InputFilesSegregation(List.empty, extractionFailures))):
      case (accIO, (path, content)) =>
        for
          acc <- accIO
          result <- validated(content) match
            case Right(value) => IO.pure(InputFilesSegregation((path -> value) :: acc.valid, acc.failed))
            case Left(exc)    =>
              logger
                .warn(genericValidationFailure(path.toString, exc.getMessage))
                .as(InputFilesSegregation(acc.valid, path :: acc.failed))
        yield result

  def validated(input: List[String]): Either[InvalidContentException, (Int, BigDecimal)] =
    for
      _ <- Either.cond(input.length == 2, (), InvalidContentException(Not2rows))
      header = input.head.split(",")
      values = input(1).split(",")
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
        .filterOrElse(_ >= 0, InvalidContentException(InvalidDebit))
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
        .filterOrElse(_ >= 0, InvalidContentException(InvalidCredit))
    yield plusAmount

  private def validatedUdf(header: Array[String], values: Array[String]): Either[InvalidContentException, Int] =
    val indexOfUdf = header.indexOf(Fields.udf)

    for
      _ <- eitherFromIndexCheck(indexOfUdf, NoUdf)
      udf <- values(indexOfUdf).toIntOption
        .toRight(InvalidContentException(InvalidUdf))
        .filterOrElse(_ >= 0, InvalidContentException(InvalidUdf))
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
