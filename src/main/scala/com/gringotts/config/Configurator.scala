package com.gringotts.config

import cats.effect.IO
import cats.effect.Resource
import com.gringotts.common.Configuration
import com.gringotts.common.Constants.Configuration.*
import com.gringotts.common.exceptions.ConfigurationException
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Paths
import scala.io.Source

object Configurator:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  def read: IO[Configuration] =
    sys.env.get(fileLocationEnvVar) match
      case None                 => IO.raiseError(ConfigurationException(ExceptionMessages.missingEnvVar))
      case Some(configFilePath) =>
        for
          _ <- logger.info(s"Loading configuration file: path=$configFilePath")
          config <- parse(configFilePath)
          _ <- logger.info(s"Configuration file loaded successfully")
          validatedConfig <- validate(config)
          _ <- logger.info("Configuration file validated successfully")
        yield createConfiguration(validatedConfig)

  def parse(configFilePath: String): IO[Map[String, String]] =
    Resource
      .fromAutoCloseable(IO.blocking(Source.fromFile(configFilePath)))
      .use { source =>
        IO(
          source
            .getLines()
            .filterNot(_.isBlank)
            .filterNot(_.trim.startsWith("#"))
            .flatMap { line =>
              line.split('=') match
                case Array(k, v) if !k.isBlank && !v.isBlank => Some(k.trim -> v.trim)
                case _                                       => None
            }
            .toMap,
        )
      }

  def validate(config: Map[String, String]): IO[Map[String, String]] =
    for
      _ <-
        if config.keySet.size != countKeys then ioRaiseErrorWithException(ExceptionMessages.missingKeys)
        else IO.unit
      _ <-
        if !isFolderKeyAlright(config, Keys.inputFolder) then
          ioRaiseErrorWithException(ExceptionMessages.inputFolderDoesntExist)
        else IO.unit
      _ <-
        if !isFolderKeyAlright(config, Keys.outputFolder) then
          ioRaiseErrorWithException(ExceptionMessages.outputFolderDoesntExist)
        else IO.unit
    yield config

  def createConfiguration(config: Map[String, String]): Configuration =
    Configuration(
      inputFolder = config(Keys.inputFolder),
      outputFolder = config(Keys.outputFolder),
      workOrderAddTemplate = config(Keys.workOrderAddTemplate),
      workOrderSubtractTemplate = config(Keys.workOrderSubtractTemplate),
    )

  private def isFolderKeyAlright(config: Map[String, String], key: String): Boolean =
    config.contains(key) && Files.exists(Paths.get(config(key)))

  private def ioRaiseErrorWithException(msg: String): IO[ConfigurationException] =
    IO.raiseError(ConfigurationException(msg))
