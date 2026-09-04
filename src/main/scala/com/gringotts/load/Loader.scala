package com.gringotts.load

import cats.effect.IO
import cats.effect.Resource
import cats.implicits.*
import com.gringotts.common.Configuration
import com.gringotts.common.SimpleFileAbstraction
import com.gringotts.transform.TransformResult
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Paths

object Loader:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  def load(transformResult: TransformResult, config: Configuration): IO[Unit] =
    for
      _ <- logger.info(s"Delivering work orders into directory path=${config.outputFolder}")
      _ <- writeFile(transformResult.summaryFile, config.outputFolder)
      _ <- logger.info(
        s"Writing the summary title=${transformResult.summaryFile.title} completed successfully",
      )
      _ <- transformResult.outputFiles.traverse { workOrder =>
        writeFile(workOrder, config.outputFolder)
          <* logger.info(s"Writing the work order ${workOrder.title} completed successfully")
      }
      _ <- logger.info("Delivering work orders completed successfully")
    yield ()

  private def writeFile(file: SimpleFileAbstraction, dirPath: String): IO[Unit] =
    val resource =
      Resource.make(IO(Files.newBufferedWriter(Paths.get(dirPath, file.title))))(writer => IO(writer.close()))

    resource.use { writer =>
      IO(writer.write(file.content))
    }
