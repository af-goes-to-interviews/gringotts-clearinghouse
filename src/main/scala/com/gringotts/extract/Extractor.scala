package com.gringotts.extract

import cats.effect.IO
import cats.effect.Resource
import cats.syntax.all.*
import com.gringotts.common.Configuration
import com.gringotts.common.ExtractedInputFile
import com.gringotts.common.State
import com.gringotts.common.exceptions.ExtractionException
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import scala.jdk.CollectionConverters.*
import scala.util.Left

object Extractor:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  def extract(state: State, config: Configuration): IO[List[ExtractedInputFile]] =
    for
      leftoverProgressDirs <- extractProgressDirs(state)
      progressDir <- createCurrentProgressDir(state)
      _ <- maybeMoveFromLeftoverProgress(leftoverProgressDirs, progressDir)
      _ <- moveFromInput(config.inputDir, progressDir)
      inputFiles <- loadAllInputFiles(progressDir)
      _ <- logger.info("Extraction completed")
    yield inputFiles

  private def loadAllInputFiles(progressDir: Path): IO[List[ExtractedInputFile]] =
    for
      _ <- logger.info(s"Extracting input files from $progressDir")
      inputFilesPaths <- extractSuitableFiles(progressDir)
      _ <- logger.info(s"Found ${inputFilesPaths.size} suitable input file(s)")
      inputFiles <- inputFilesPaths.traverse: inputFilePath =>
        logger.info(s"Loading input file: path=${inputFilePath.toString}") *> IO
          .blocking(Files.readAllLines(inputFilePath).asScala.toList)
          .map(content => ExtractedInputFile(inputFilePath, Right(content)))
          .handleErrorWith(problem =>
            logger.error(problem)(s"Failed to read file $inputFilePath")
              *> IO.pure(ExtractedInputFile(inputFilePath, Left(ExtractionException(problem.getMessage)))),
          )
    yield inputFiles

  private def createCurrentProgressDir(state: State): IO[Path] =
    for
      _ <- logger.info(s"Creating current progress directory ${state.progressDir}")
      progressDir <- IO.blocking(Files.createDirectory(state.progressDir))
      _ <- logger.info(s"Progress directory $progressDir successfully created")
    yield progressDir

  private def maybeMoveFromLeftoverProgress(leftoverProgressDirs: List[Path], progressDir: Path) =
    if leftoverProgressDirs.nonEmpty then
      logger.info(s"Processing ${leftoverProgressDirs.size} leftover progress directories")
      *> leftoverProgressDirs.traverse: dir =>
        moveContentsAndRemoveDir(progressDir, dir)
    else IO.unit

  private def extractProgressDirs(state: State) =
    for
      _ <- logger.info(s"Checking for leftover progress directories in ${state.stateDir}")
      files <- Resource
        .fromAutoCloseable(IO.blocking(Files.list(state.stateDir)))
        .use: paths =>
          IO.blocking:
            paths
              .iterator()
              .asScala
              .filter(Files.isDirectory(_))
              .filter(_.getFileName.toString.startsWith("progress"))
              .toList
      _ <- logger.info(s"Found ${files.size} leftover progress directories in ${state.stateDir}")
    yield files

  private def moveContentsAndRemoveDir(progressDir: Path, dir: Path): IO[Unit] =
    for
      files <- extractSuitableFiles(dir)
      _ <- logger.info(s"Moving ${files.size} input files from $dir to $progressDir")
      _ <- files.traverse_ : file =>
        IO.blocking:
          Files.move(file, progressDir.resolve(file.getFileName))
      _ <- IO.blocking(Files.delete(dir))
      _ <- logger.info(s"Moved ${files.size} input files from $dir and removed $dir")
    yield ()

  private def moveFromInput(src: Path, target: Path): IO[Unit] =
    for
      files <- extractSuitableFiles(src)
      _ <- logger.info(s"Moving ${files.size} input files from $src to $target")
      _ <- files.traverse_ : file =>
        IO.blocking:
          Files.move(file, target.resolve(file.getFileName))
      _ <- logger.info(s"Moved ${files.size} input files from $src to $target")
    yield ()

  private def extractSuitableFiles(dir: Path): IO[List[Path]] =
    Resource
      .fromAutoCloseable(IO.blocking(Files.list(dir)))
      .use: paths =>
        IO.blocking:
          paths
            .iterator()
            .asScala
            .filter(Files.isRegularFile(_))
            .filter(_.toString.endsWith(".in"))
            .toList
