package com.gringotts

import cats.effect.Clock
import cats.effect.ExitCode
import cats.effect.IO
import cats.effect.IOApp
import cats.effect.kernel.Resource
import com.gringotts.config.Configuration
import com.gringotts.config.Configurator
import com.gringotts.pipeline.State
import com.gringotts.pipeline.extract.Extractor
import com.gringotts.pipeline.load.Loader
import com.gringotts.pipeline.transform.Transformer
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import scala.jdk.CollectionConverters.*
import scala.util.matching.Regex

object GringottsClearinghouse extends IOApp:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
  private val HomeDir: String = "gringotts-clearinghouse.homeDir"
  private val RunMarkerPattern: String = "run_(\\d+_\\d+)\\.progress"

  override def run(args: List[String]): IO[ExitCode] =
    val ioActions = for
      chassis <- setup()
      (state, config) = chassis
      recoveryConclusion <- checkHungSuccessScenario(state, config)
      _ <- recoveryConclusion match
        case RecoveryConclusion.Recovered =>
          logger.info(s"Recovered previous run. Re-run the pipeline if there's new input.")
        case RecoveryConclusion.KeepGoing =>
          for
            markerFile <- createMarkerFile(state, config)
            ingested <- Extractor.extract(state, config)
            transformed <- Transformer.transform(state, config, ingested)
            _ <- Loader.load(state, config, transformed)
            _ <- updateMarkerFile(state: State, config: Configuration)
          yield ()
    yield ()

    ioActions.attempt.flatMap {
      case Left(problem) =>
        logger.error(problem)(
          "Pipeline completed unsuccessfully",
        ) *> IO.pure(ExitCode.Error)
      case Right(_) => logger.info("Pipeline completed successfully") *> IO.pure(ExitCode.Success)
    }

  private enum RecoveryConclusion:
    case Recovered
    case KeepGoing

  private def setup(): IO[(State, Configuration)] =
    for
      startedAt <- Clock[IO].realTimeInstant
      homeDirPath <- IO.fromEither(parseSystemProperties())
      config <- Configurator.read(Paths.get(homeDirPath))
      result <- createMandatoryDirs(config)
      state = State(ProcessHandle.current().pid, startedAt, result._1, result._2)
    yield (state, config)

  private def createMandatoryDirs(config: Configuration): IO[(Path, Path)] =
    val stateDir = config.homeDir.resolve("state")
    val failedDir = stateDir.resolve("failed")

    IO.blocking(Files.createDirectories(failedDir))
      .as((stateDir, failedDir))

  private def parseSystemProperties(): Either[Throwable, String] =
    Option(System.getProperty(HomeDir)) match
      case Some(path) => Right(path)
      case _          => Left(new IllegalArgumentException(s"Missing system property $HomeDir"))

  private def checkHungSuccessScenario(state: State, config: Configuration): IO[RecoveryConclusion] =
    for
      _ <- logger.info(s"Checking if there is a leftover progress run marker in ${config.outputDir}")
      maybeProgressRunMarker <- Resource
        .fromAutoCloseable(IO.blocking(Files.list(config.outputDir)))
        .use: paths =>
          IO.blocking(paths.iterator().asScala.find(_.getFileName.toString.matches(RunMarkerPattern)))
      result <- maybeProgressRunMarker match
        case Some(path) => attemptRecovery(state, config, path)
        case None       =>
          logger.info(s"No leftover progress run marker found in ${config.outputDir}") *> IO.pure(
            RecoveryConclusion.KeepGoing,
          )
    yield result

  private def attemptRecovery(state: State, config: Configuration, runMarkerPath: Path): IO[RecoveryConclusion] =
    for
      _ <- logger.info(s"Identified a leftover progress run marker $runMarkerPath")
      _ <- logger.info(s"Checking if there's a corresponding state/success directory")
      result <- RunMarkerPattern.r.findFirstMatchIn(runMarkerPath.getFileName.toString) match
        case Some(m) =>
          val successDirName = s"success_${m.group(1)}"
          processRecovery(state, config, successDirName, runMarkerPath)
        case None =>
          logger.warn(s"Could not parse ${runMarkerPath.getFileName}") *> IO.pure(RecoveryConclusion.KeepGoing)
    yield result

  private def processRecovery(
      state: State,
      config: Configuration,
      successDirName: String,
      runMarkerPath: Path,
  ): IO[RecoveryConclusion] =
    for
      existsSuccessDir <- IO.blocking(Files.exists(state.stateDir.resolve(successDirName)))
      result <-
        if existsSuccessDir then
          val successMarkerName = runMarkerPath.getFileName.toString.stripSuffix(".progress") + ".success"
          for
            _ <- logger.info(s"Found $successDirName. Will flip ${runMarkerPath.getFileName} to $successMarkerName")
            _ <- IO.blocking(Files.move(runMarkerPath, runMarkerPath.resolveSibling(successMarkerName)))
            _ <- logger.info(s"Renamed ${runMarkerPath.getFileName} to $successMarkerName")
          yield RecoveryConclusion.Recovered
        else
          logger.warn(
            s"Could not find $successDirName. Removing everything from ${config.outputDir} so usual execution may ensue",
          ) *> clearOutput(config) *> IO.pure(RecoveryConclusion.KeepGoing)
    yield result

  private def clearOutput(config: Configuration): IO[Unit] =
    Resource
      .fromAutoCloseable(IO.blocking(Files.list(config.outputDir)))
      .use: paths =>
        IO.blocking:
          paths.iterator().asScala.foreach(Files.delete)

  private def createMarkerFile(state: State, config: Configuration): IO[Path] =
    for
      _ <- logger.info(s"Creating run marker ${state.progressMarkerFileName}")
      path <- IO.blocking(Files.createFile(config.outputDir.resolve(state.progressMarkerFileName)))
      _ <- logger.info(s"Run marker ${state.progressMarkerFileName} created")
    yield path

  private def updateMarkerFile(state: State, config: Configuration): IO[Unit] =
    for
      _ <- logger.info(s"Updating run marker to signal success")
      _ <- IO.blocking(
        Files.move(
          config.outputDir.resolve(state.progressMarkerFileName),
          config.outputDir.resolve(state.successMarkerFileName),
        ),
      )
      _ <- logger.info(s"Run marker successfully updated to ${state.successMarkerFileName}")
    yield ()
