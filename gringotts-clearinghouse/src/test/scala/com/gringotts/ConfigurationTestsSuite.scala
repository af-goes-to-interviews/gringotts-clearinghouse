package com.gringotts

import cats.effect.testing.scalatest.AsyncIOSpec
import cats.effect.{IO, Resource}
import com.gringotts.common.Constants
import com.gringotts.common.Constants.ExceptionMessage
import com.gringotts.config.{Configuration, ConfigurationException}
import org.scalatest.BeforeAndAfterAll
import org.scalatest.funsuite.AsyncFunSuite
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.{Files, Paths}
import scala.collection.mutable.ArrayBuffer

class ConfigurationTestsSuite extends AsyncFunSuite with AsyncIOSpec with BeforeAndAfterAll:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
  private val temporaryFilesPaths = ArrayBuffer.empty[String]

  private def createTempFile(content: String): String =
    val tempFile = Files.createTempFile("gringotts_clearinghouse_test_", ".txt")
    Files.write(tempFile, content.getBytes)
    temporaryFilesPaths += tempFile.toString

    tempFile.toString

  private def fullConfigMap =
    val input = Files.createTempDirectory("gringotts_clearinghouse_input").toString
    val output = Files.createTempDirectory("gringotts_clearinghouse_output").toString
    temporaryFilesPaths += input
    temporaryFilesPaths += output

    Map(
      Constants.Configuration.keyInputFolder -> input,
      Constants.Configuration.keyOutputFolder -> output,
      Constants.Configuration.keyWorkOrderTemplate -> "placeholder"
    )

  test("Parse - success") {
    val configFilePath = createTempFile(
      """thing=hello
        |
        |=nope
        |not-this-one    =
        |# some comment
        |  ### another comment
        | anotherThing =   anotherHello
        |""".stripMargin)

    Configuration.parse(configFilePath).asserting(result =>
      assert(result.keySet.size == 2)
      assert(result.get("thing").contains("hello"))
      assert(result.get("anotherThing").contains("anotherHello"))
    )
  }

  test("Validate - success") {
    Configuration.validate(fullConfigMap).assertNoException
  }

  test("Validate - failure - not all keys are present") {
    Configuration.validate(Map.empty)
      .assertThrowsWithMessage[ConfigurationException](ExceptionMessage.missingKeys)
  }

  test("Validate - failure - input folder doesn't exist") {
    Configuration.validate(fullConfigMap + (Constants.Configuration.keyInputFolder -> "fhaiufspfada"))
      .assertThrowsWithMessage[ConfigurationException](ExceptionMessage.inputFolderDoesntExist)
  }

  test("Validate - failure - output folder doesn't exist") {
    Configuration.validate(fullConfigMap + (Constants.Configuration.keyOutputFolder -> "gjdkghaldhghg"))
      .assertThrowsWithMessage[ConfigurationException](ExceptionMessage.outputFolderDoesntExist)
  }

  override def afterAll(): Unit =
    temporaryFilesPaths.foreach(path =>
      Files.deleteIfExists(Paths.get(path))
    )

    super.afterAll()