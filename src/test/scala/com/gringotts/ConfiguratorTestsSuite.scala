package com.gringotts

import cats.effect.IO
import com.gringotts.common.Configuration.*
import com.gringotts.common.exceptions.ConfigurationException.*
import com.gringotts.config.Configurator
import com.gringotts.testkit.TempFilesCleanup
import munit.CatsEffectSuite
import munit.ScalaCheckSuite
import org.scalacheck.Gen
import org.scalacheck.Prop
import org.scalacheck.Prop.forAll
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import scala.collection.mutable.ArrayBuffer

class ConfiguratorTestsSuite extends CatsEffectSuite, ScalaCheckSuite, TempFilesCleanup:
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
      Keys.InputFolder -> input.toString,
      Keys.OutputFolder -> output.toString,
      Keys.WorkOrderAddTemplate -> "placeholder 1",
      Keys.WorkOrderSubtractTemplate -> "placeholder 2",
    )

  test("Read - success"):
    Configurator
      .read(createTempFile("""INPUT_FOLDER=/
                             |OUTPUT_FOLDER=/
                             |WORK_ORDER_ADD_GOLD_TEMPLATE=ccc
                             |WORK_ORDER_SUBTRACT_GOLD_TEMPLATE=ddd""".stripMargin).toString)
      .map: result =>
        assert(result.inputFolder.nonEmpty)
        assert(result.outputFolder.nonEmpty)
        assert(result.workOrderAddTemplate.nonEmpty)
        assert(result.workOrderSubtractTemplate.nonEmpty)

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
      .map: result =>
        assert(result.keySet.size == 2)
        assert(result.get("thing").contains("hello"))
        assert(result.get("anotherThing").contains("anotherHello"))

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
          assertEquals(InputFolderDoesntExist, error.getMessage)
        case Right(result) =>
          println("test")
          fail("Unexpected success")
      }

  test("Validate - failure - not all keys are present"):
    Configurator
      .validate(Map.empty)
      .attempt
      .map {
        case Left(error)   => assertEquals(MissingKeys, error.getMessage)
        case Right(result) => fail("Unexpected success")
      }

  test("Validate - failure - input folder doesn't exist"):
    Configurator
      .validate(fullConfigMap + (Keys.InputFolder -> "fhaiufspfada"))
      .attempt
      .map {
        case Left(error)   => assertEquals(InputFolderDoesntExist, error.getMessage)
        case Right(result) => fail("Unexpected success")
      }

  test("Validate - failure - output folder doesn't exist"):
    Configurator
      .validate(fullConfigMap + (Keys.OutputFolder -> "gjdkghaldhghg"))
      .attempt
      .map {
        case Left(error)   => assertEquals(OutputFolderDoesntExist, error.getMessage)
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
          Keys.InputFolder -> inputFolder,
          Keys.OutputFolder -> outputFolder,
          Keys.WorkOrderAddTemplate -> addTemplate,
          Keys.WorkOrderSubtractTemplate -> subtractTemplate,
        ),
      )

      assert(config.inputFolder == inputFolder)
      assert(config.outputFolder == outputFolder)
      assert(config.workOrderAddTemplate == addTemplate)
      assert(config.workOrderSubtractTemplate == subtractTemplate)
    }

  override def afterAll(): Unit =
    temporaryFilesPaths.foreach(deleteSilently)

    super.afterAll()
