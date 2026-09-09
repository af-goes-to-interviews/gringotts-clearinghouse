package com.gringotts.config

import cats.effect.IO
import com.gringotts.common.Configuration
import com.gringotts.common.Configuration.*
import com.gringotts.common.exceptions.ConfigurationException
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Paths
import scala.jdk.CollectionConverters.*

import ConfigurationException.*

object Configurator:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  def read: IO[Configuration] =
    sys.env.get(FileLocationEnvVar) match
      case None                 => IO.raiseError(ConfigurationException(MissingEnvVar))
      case Some(configFilePath) =>
        for
          _ <- logger.info(s"Loading configuration file: path=$configFilePath")
          config <- parse(configFilePath)
          _ <- logger.info("Configuration file loaded successfully")
          validatedConfig <- validate(config)
          _ <- logger.info("Configuration file validated successfully")
        yield createConfiguration(validatedConfig)

  def parse(configFilePath: String): IO[Map[String, String]] =
    IO.blocking(
      Files
        .readAllLines(Paths.get(configFilePath))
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
      _ <- IO.raiseWhen(!isFolderKeyAlright(config, Keys.InputFolder))(
        ConfigurationException(InputFolderDoesntExist),
      )
      _ <- IO.raiseWhen(!isFolderKeyAlright(config, Keys.OutputFolder))(
        ConfigurationException(OutputFolderDoesntExist),
      )
    yield config

  def createConfiguration(config: Map[String, String]): Configuration =
    Configuration(
      inputFolder = config(Keys.InputFolder),
      outputFolder = config(Keys.OutputFolder),
      workOrderAddTemplate = config(Keys.WorkOrderAddTemplate),
      workOrderSubtractTemplate = config(Keys.WorkOrderSubtractTemplate),
    )

  private def isFolderKeyAlright(config: Map[String, String], key: String): Boolean =
    config.contains(key) && Files.exists(Paths.get(config(key)))
