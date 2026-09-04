package com.gringotts

import cats.effect.IO
import com.gringotts.common.Constants.Configuration.ExceptionMessages
import com.gringotts.common.Constants.Configuration.Keys
import com.gringotts.config.Configurator
import munit.{ CatsEffectSuite, ScalaCheckSuite }
import org.scalacheck.Gen
import org.scalacheck.Prop
import org.scalacheck.Prop.forAll
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import scala.collection.mutable.ArrayBuffer

class ConfiguratorTestsSuite extends CatsEffectSuite with ScalaCheckSuite:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
  private val temporaryFilesPaths = ArrayBuffer.empty[Path]

  private def createTempFile(content: String): Path =
    val tempFile = Files.createTempFile("gringotts_clearinghouse_test_", ".txt")
    Files.write(tempFile, content.getBytes)
    temporaryFilesPaths += tempFile

    tempFile

  private def fullConfigMap =
    val input = Files.createTempDirectory("gringotts_clearinghouse_input")
    val output = Files.createTempDirectory("gringotts_clearinghouse_output")
    temporaryFilesPaths += input
    temporaryFilesPaths += output

    Map(
      Keys.inputFolder -> input.toString,
      Keys.outputFolder -> output.toString,
      Keys.workOrderAddTemplate -> "placeholder 1",
      Keys.workOrderSubtractTemplate -> "placeholder 2",
    )

  test("Parse - success"):
    val configFilePath = createTempFile("""thing=hello
                                          |
                                          |=nope
                                          |not-this-one    =
                                          |# some comment
                                          |  ### another comment
                                          | anotherThing =   anotherHello
                                          |""".stripMargin)

    Configurator
      .parse(configFilePath.toString)
      .attempt
      .map {
        case Left(error)   => fail("Unexpected failure", error)
        case Right(result) =>
          assert(result.keySet.size == 2)
          assert(result.get("thing").contains("hello"))
          assert(result.get("anotherThing").contains("anotherHello"))
      }

  test("Validate - success"):
    Configurator
      .validate(fullConfigMap)
      .attempt
      .map: result =>
        result.isRight

  test("Validate - failure - bogus keys"):
    Configurator
      .validate(Map("k1" -> "v1", "k2" -> "v2", "k3" -> "v3", "k4" -> "v4"))
      .attempt
      .map {
        case Left(error) =>
          println("hello? " + error.getMessage)
          assertEquals(ExceptionMessages.inputFolderDoesntExist, error.getMessage)
        case Right(result) =>
          println("test")
          fail("Unexpected success")
      }

  test("Validate - failure - not all keys are present"):
    Configurator
      .validate(Map.empty)
      .attempt
      .map {
        case Left(error)   => assertEquals(ExceptionMessages.missingKeys, error.getMessage)
        case Right(result) => fail("Unexpected success")
      }

  test("Validate - failure - input folder doesn't exist"):
    Configurator
      .validate(fullConfigMap + (Keys.inputFolder -> "fhaiufspfada"))
      .attempt
      .map {
        case Left(error)   => assertEquals(ExceptionMessages.inputFolderDoesntExist, error.getMessage)
        case Right(result) => fail("Unexpected success")
      }

  test("Validate - failure - output folder doesn't exist"):
    Configurator
      .validate(fullConfigMap + (Keys.outputFolder -> "gjdkghaldhghg"))
      .attempt
      .map {
        case Left(error)   => assertEquals(ExceptionMessages.outputFolderDoesntExist, error.getMessage)
        case Right(result) => fail("Unexpected success")
      }

  private val validConfigGen =
    for
      inputFolder <- Gen.alphaNumStr.suchThat(_.nonEmpty)
      outputFolder <- Gen.alphaNumStr.suchThat(_.nonEmpty)
      addTemplate <- Gen.alphaNumStr.suchThat(_.nonEmpty)
      subtractTemplate <- Gen.alphaNumStr.suchThat(_.nonEmpty)
    yield (inputFolder, outputFolder, addTemplate, subtractTemplate)

  property("Create - success"):
    forAll(validConfigGen) { case (inputFolder, outputFolder, addTemplate, subtractTemplate) =>
      val config = Configurator.createConfiguration(
        Map(
          Keys.inputFolder -> inputFolder,
          Keys.outputFolder -> outputFolder,
          Keys.workOrderAddTemplate -> addTemplate,
          Keys.workOrderSubtractTemplate -> subtractTemplate,
        ),
      )

      assert(config.inputFolder == inputFolder)
      assert(config.outputFolder == outputFolder)
      assert(config.workOrderAddTemplate == addTemplate)
      assert(config.workOrderSubtractTemplate == subtractTemplate)
    }

  override def afterAll(): Unit =
    temporaryFilesPaths.foreach: path =>
      try Files.deleteIfExists(path)
      catch case _: Exception => ()

    super.afterAll()
