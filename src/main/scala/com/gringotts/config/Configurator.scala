package com.gringotts.config

import cats.effect.IO
import com.gringotts.common.Configuration
import com.gringotts.common.Configuration.*
import com.gringotts.common.exceptions.ConfigurationException
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import scala.jdk.CollectionConverters.*

import ConfigurationException.*

object Configurator:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
  private val ConfFileName = "gringotts-clearinghouse.conf"

  def read(homeDirPath: Path): IO[Configuration] =
    for
      _ <- logger.info(s"Loading configuration file $ConfFileName from directory $homeDirPath")
      config <- parse(homeDirPath)
      _ <- logger.info(s"Loaded configuration file $ConfFileName")
      validatedConfig <- validate(config)
      _ <- logger.info(s"Validated configuration file $ConfFileName")
    yield createConfiguration(homeDirPath, validatedConfig)

  def parse(homeDirPath: Path): IO[Map[String, String]] =
    IO.blocking(
      Files
        .readAllLines(homeDirPath.resolve(ConfFileName))
        .asScala
        .toList
        .filterNot(_.isBlank)
        .filterNot(_.trim.startsWith("#"))
        .flatMap { line =>
          line.split('=') match
            case Array(k, v) if !k.isBlank && !v.isBlank => Some(k.trim -> v.trim)
            case _                                       => None
        }
        .toMap,
    )

  def validate(config: Map[String, String]): IO[Map[String, String]] =
    for
      _ <- IO.raiseWhen(config.size != CountKeys)(ConfigurationException(MissingKeys))
      _ <- IO.raiseWhen(!isFolderKeyAlright(config, Keys.InputDir))(
        ConfigurationException(InputDirectoryDoesntExist),
      )
      _ <- IO.raiseWhen(!isFolderKeyAlright(config, Keys.OutputDir))(
        ConfigurationException(OutputDirectoryDoesntExist),
      )
    yield config

  def createConfiguration(homeDirPath: Path, config: Map[String, String]): Configuration =
    Configuration(
      inputDir = Paths.get(config(Keys.InputDir)),
      outputDir = Paths.get(config(Keys.OutputDir)),
      workOrderAddTemplate = config(Keys.WorkOrderAddTemplate),
      workOrderSubtractTemplate = config(Keys.WorkOrderSubtractTemplate),
      homeDir = homeDirPath,
    )

  private def isFolderKeyAlright(config: Map[String, String], key: String): Boolean =
    config.contains(key) && Files.exists(Paths.get(config(key)))
