package com.gringotts.config

import cats.effect.{IO, Resource}
import com.gringotts.common.Constants
import com.gringotts.common.Constants.Configuration.*
import com.gringotts.common.Constants.ExceptionMessage
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.{Files, Paths}
import scala.io.Source

object Configuration:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  def read: IO[Map[String, String]] =
    sys.env.get(fileLocationEnvVar) match
      case None => IO.raiseError(ConfigurationException(ExceptionMessage.missingEnvVar))
      case Some(configFilePath) =>
        for
          _ <- logger.info(s"Loading configuration file: path=$configFilePath")
          config <- parse(configFilePath)
          _ <- logger.info(s"Loaded configuration successfully")
          validatedConfig <- validate(config)
          _ <- logger.info("Validated configuration successfully")
        yield validatedConfig

  def parse(configFilePath: String): IO[Map[String, String]] =
    Resource.fromAutoCloseable(IO(Source.fromFile(configFilePath))).use { source =>
      IO(source.getLines()
        .filterNot(_.isBlank).filterNot(_.trim.startsWith("#"))
        .flatMap { line =>
          line.split('=') match
            case Array(k, v) if !k.isBlank && !v.isBlank => Some(k.trim -> v.trim)
            case _ => None
        }.toMap)
    }

  def validate(config: Map[String, String]): IO[Map[String, String]] =
    for
      _ <- if config.keySet.size != countKeys then ioRaiseErrorWithException(ExceptionMessage.missingKeys) else IO.unit
      _ <- if !isFolderKeyAlright(config, keyInputFolder) then ioRaiseErrorWithException(ExceptionMessage.inputFolderDoesntExist) else IO.unit
      _ <- if !isFolderKeyAlright(config, keyOutputFolder) then ioRaiseErrorWithException(ExceptionMessage.outputFolderDoesntExist) else IO.unit
    yield config

  private def isFolderKeyAlright(config: Map[String, String], key: String): Boolean =
    config.contains(key) && Files.exists(Paths.get(config(key)))

  private def ioRaiseErrorWithException(msg: String): IO[ConfigurationException] =
    IO.raiseError(ConfigurationException(msg))