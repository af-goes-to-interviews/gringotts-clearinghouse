package com.gringotts

import cats.effect.ExitCode
import cats.effect.IO
import cats.effect.IOApp
import com.gringotts.config.Configurator
import com.gringotts.extract.Extractor
import com.gringotts.load.Loader
import com.gringotts.transform.Transformer
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

object GringottsClearinghouse extends IOApp:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  override def run(args: List[String]): IO[ExitCode] =
    val ioActions = for
      config <- Configurator.read
      ingested <- Extractor.extract(config.inputFolder)
      transformed <- Transformer.transform(ingested, config)
      _ <- Loader.load(transformed, config)
    yield ()

    ioActions.attempt.flatMap {
      case Left(problem) =>
        logger.error(problem)(
          "Pipeline failed with an exception. Please clean the output folder and retry.",
        ) *> IO.pure(ExitCode.Error)
      case Right(_) => logger.info("Pipeline completed successfully") *> IO.pure(ExitCode.Success)
    }
