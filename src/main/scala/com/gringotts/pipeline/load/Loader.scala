package com.gringotts.pipeline.load

import cats.effect.IO
import cats.implicits.*
import com.gringotts.config.Configuration
import com.gringotts.domain.SimpleFileAbstraction
import com.gringotts.pipeline.State
import com.gringotts.pipeline.transform.TransformResult
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path

object Loader:
  private val logger = Slf4jLogger.getLogger[IO]

  def load(state: State, config: Configuration, transformResult: TransformResult): IO[Unit] =
    for
      progress <- writeProgressToOutput(config, transformResult)
      (progressSummaryFile, progressWorkOrders) = progress
      _ <- removeProgressMarkers(progressSummaryFile, progressWorkOrders)
      _ <- cleanStateProgressDir(state)
    yield ()

  private def writeProgressToOutput(config: Configuration, transformResult: TransformResult): IO[(Path, List[Path])] =
    for
      _ <- logger.info(
        s"Starting to deliver ${transformResult.outputFiles.size} progress work orders and 1 summary into directory ${config.outputDir}",
      )
      progressSummaryFile <- writeFile(transformResult.summaryFile, config.outputDir)
      _ <- logger.info(s"Delivered the summary ${transformResult.summaryFile.name}")
      progressWorkOrders <- transformResult.outputFiles.traverse: workOrder =>
        writeFile(workOrder, config.outputDir)
          <* logger.info(s"Delivered the work order ${workOrder.name}")
      _ <- logger.info(
        s"Finished delivering ${transformResult.outputFiles.size} progress work orders and 1 summary into directory ${config.outputDir}",
      )
    yield (progressSummaryFile, progressWorkOrders)

  private def writeFile(file: SimpleFileAbstraction, dirPath: Path): IO[Path] =
    IO.blocking(Files.writeString(dirPath.resolve(file.name), file.content))

  private def removeProgressMarkers(progressSummaryFile: Path, progressWorkOrders: List[Path]): IO[Unit] =
    extension (p: Path)
      private def withoutProgressMarker: Path = p.resolveSibling(p.getFileName.toString.stripSuffix(".progress"))

    for
      _ <- logger.info(
        s"Starting to remove the progress markers from ${progressWorkOrders.size} work orders and 1 summary",
      )
      _ <- progressWorkOrders.traverse_ : progressWorkOrder =>
        IO.blocking(Files.move(progressWorkOrder, progressWorkOrder.withoutProgressMarker))
      _ <- IO.blocking(Files.move(progressSummaryFile, progressSummaryFile.withoutProgressMarker))
      _ <- logger.info(s"Removed the progress markers from ${progressWorkOrders.size} work orders and 1 summary")
    yield ()

  private def cleanStateProgressDir(state: State): IO[Unit] =
    for
      _ <- logger.info(s"Starting to rename ${state.progressDir} to ${state.successDir}")
      _ <- IO.blocking(Files.move(state.progressDir, state.successDir))
      _ <- logger.info(s"Renamed ${state.progressDir} to ${state.successDir}")
    yield ()
