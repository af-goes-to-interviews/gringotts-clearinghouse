package com.gringotts.extract

import cats.effect.IO
import cats.effect.Resource
import cats.syntax.all.*
import com.gringotts.common.exceptions.ExtractionException
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import scala.io.Source
import scala.jdk.CollectionConverters.*
import scala.util.Left

object Extractor:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  def extract(inputFolderPath: String): IO[Map[Path, Either[ExtractionException, String]]] =
    for
      _ <- logger.info(s"Extracting input files from path=$inputFolderPath")
      inputFilesPaths <- extractSuitableFiles(inputFolderPath)
      _ <- logger.info(s"Found ${inputFilesPaths.size} suitable input file(s)")
      pairs <- inputFilesPaths.traverse { inputFilePath =>
        logger.info(s"Loading input file: path=${inputFilePath.toString}")
          *> enrichWithContent(inputFilePath)
            .handleErrorWith(problem =>
              logger.error(problem)(s"Failed to read file: path=${inputFilePath.toString}")
                *> IO.pure(inputFilePath -> Left(ExtractionException(problem.getMessage))),
            )
      }
      _ <- logger.info("Extraction completed successfully")
    yield pairs.toMap

  private def extractSuitableFiles(inputFolderPath: String): IO[List[Path]] =
    Resource
      .fromAutoCloseable(IO.blocking(Files.list(Paths.get(inputFolderPath))))
      .use { resource =>
        IO.blocking(
          resource
            .iterator()
            .asScala
            .filter(Files.isRegularFile(_))
            .filter(_.toString.endsWith(".in"))
            .toList,
        )
      }

  private def enrichWithContent(path: Path): IO[(Path, Either[ExtractionException, String])] =
    Resource
      .fromAutoCloseable(IO.blocking(Source.fromFile(path.toFile)))
      .use { resource =>
        IO(path -> Right(resource.mkString))
      }
