package com.gringotts.pipeline.transform

import cats.effect.IO
import cats.implicits.*
import com.gringotts.config.Configuration
import com.gringotts.domain.CoinsAmount
import com.gringotts.domain.CoinsAmount.CoinsAmount
import com.gringotts.domain.ExtractedInputFile
import com.gringotts.domain.SimpleFileAbstraction
import com.gringotts.domain.VaultId
import com.gringotts.domain.VaultId.VaultId
import com.gringotts.pipeline.State
import com.gringotts.pipeline.transform.InvalidContentException.*
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path

object Transformer:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  object Fields:
    val Credit = "Credit"
    val Debit = "Debit"
    val Udf = "UDF"

  private case class InputFilesSegregation(
      valid: List[(Path, (VaultId, CoinsAmount))],
      failed: List[Path],
  )

  def transform(state: State, config: Configuration, input: List[ExtractedInputFile]): IO[TransformResult] =
    for
      segregation <- validInputContentsFrom(input)
      (inputContents, failed) = (segregation.valid, segregation.failed)
      _ <- maybeMoveToFailed(state, failed)
      vaultToAmount <- IO.pure(aggregated(inputContents))
      _ <- logger.info(s"Found ${vaultToAmount.size} vault(s) that need to be visited")
    yield TransformResult(
      SimpleFileAbstraction.summaryFile(vaultToAmount, state.formattedStartDate),
      vaultToAmount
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

  def validated(input: List[String]): Either[InvalidContentException, (VaultId, CoinsAmount)] =
    for
      _ <- Either.cond(input.length == 2, (), InvalidContentException(Not2rows))
      header = input.head.split(",")
      values = input(1).split(",")
      _ <- Either.cond(
        header.length == values.length,
        (),
        InvalidContentException(HeaderAndContentFields),
      )
      validatedNonNegLong = validatedValue(header, values)(_.toLongOption.filter(_ >= 0))
      validatedPosInt = validatedValue(header, values)(_.toIntOption.filter(_ > 0))
      debitAmount <- validatedNonNegLong(Fields.Debit, NoDebit, InvalidDebit)
      creditAmount <- validatedNonNegLong(Fields.Credit, NoCredit, InvalidCredit)
      vaultId <- validatedPosInt(Fields.Udf, NoUdf, InvalidUdf)
    yield (VaultId(vaultId), CoinsAmount(creditAmount - debitAmount))

  private def validatedValue[T](
      header: Array[String],
      values: Array[String],
  )(
      parse: String => Option[T],
  )(field: String, notFoundMsg: String, invalidMsg: String): Either[InvalidContentException, T] =
    header.indexOf(field) match
      case -1 => Left(InvalidContentException(notFoundMsg))
      case i  => parse(values(i)).toRight(InvalidContentException(invalidMsg))

  def aggregated(inputFiles: List[(Path, (VaultId, CoinsAmount))]): Map[VaultId, CoinsAmount] =
    inputFiles
      .map:
        case (_, (vaultId, amount)) => vaultId -> amount
      .groupBy(_._1) // vaultId
      .view
      .mapValues(_.map(_._2).total)
      .filter(_._2.isMeaningful)
      .toMap
