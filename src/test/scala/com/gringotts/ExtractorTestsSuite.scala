package com.gringotts

import cats.effect.IO
import com.gringotts.extract.Extractor
import munit.CatsEffectSuite
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import scala.collection.mutable.ArrayBuffer

class ExtractorTestsSuite extends CatsEffectSuite:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
  private val temporaryFiles: ArrayBuffer[Path] = ArrayBuffer[Path]()

  test("Extract - success"):
    val inputDirPath = Files.createTempDirectory("gringotts_clearinghouse_input")
    val validFilePath = Files.createTempFile(inputDirPath, "valid_file", ".in")
    Files.write(validFilePath, "Hello!".getBytes)

    temporaryFiles += validFilePath
    temporaryFiles += Files.createTempFile(inputDirPath, "invalid_file", ".mystery")
    temporaryFiles += inputDirPath

    Extractor
      .extract(inputDirPath.toString)
      .attempt
      .map {
        case Left(error)   => fail("Unexpected failure", error)
        case Right(result) =>
          assert(result.size == 1)
          assert(result.keysIterator.next().toString.contains("valid_file"))
          assert(result.valuesIterator.next().contains("Hello!"))
      }

  override def afterAll(): Unit =
    temporaryFiles.foreach: path =>
      try Files.deleteIfExists(path)
      catch case _: Exception => ()

    super.afterAll()
