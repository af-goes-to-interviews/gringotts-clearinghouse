package com.gringotts

import com.gringotts.common.Configuration.*
import com.gringotts.common.exceptions.ConfigurationException.*
import com.gringotts.config.Configurator
import com.gringotts.testkit.TempFilesTestsSuiteBase
import munit.ScalaCheckSuite
import org.scalacheck.Gen
import org.scalacheck.Prop
import org.scalacheck.Prop.forAll

import java.nio.file.Path

class ConfiguratorTestsSuite extends TempFilesTestsSuiteBase, ScalaCheckSuite:
  test("Configurator - valid conf file - produces configuration"):
    writeConfFile(
      homeDir,
      """INPUT_DIR=/
        |OUTPUT_DIR=/
        |WORK_ORDER_ADD_GOLD_TEMPLATE=ccc
        |WORK_ORDER_SUBTRACT_GOLD_TEMPLATE=ddd""".stripMargin,
    )

    Configurator
      .read(homeDir)
      .map: result =>
        assert(result.workOrderAddTemplate.nonEmpty)
        assert(result.workOrderSubtractTemplate.nonEmpty)

  test("Configurator - conf file with comments and gibberish - extracts valid key-value pairs"):
    writeConfFile(
      homeDir,
      """thing=hello
        |
        |=nope
        |not-this-one    =
        |# some comment
        |  ### another comment
        | anotherThing =   anotherHello
        |""".stripMargin,
    )

    Configurator
      .parse(homeDir)
      .map: result =>
        assertEquals(result.keySet.size, 2)
        assert(result.get("thing").contains("hello"))
        assert(result.get("anotherThing").contains("anotherHello"))

  private def fullConfigMap: Map[String, String] =
    Map(
      Keys.InputDir -> homeDir.resolve("input").toString,
      Keys.OutputDir -> homeDir.resolve("output").toString,
      Keys.WorkOrderAddTemplate -> "placeholder 1",
      Keys.WorkOrderSubtractTemplate -> "placeholder 2",
    )

  test("Configurator - valid conf file - passes validation"):
    Configurator
      .validate(fullConfigMap)
      .attempt
      .map: result =>
        result.isRight

  test("Configurator - conf file with bogus keys - does not pass validation"):
    Configurator
      .validate(Map("k1" -> "v1", "k2" -> "v2", "k3" -> "v3", "k4" -> "v4"))
      .attempt
      .map:
        case Left(error) =>
          assertEquals(InputDirectoryDoesntExist, error.getMessage)
        case Right(result) =>
          fail("Unexpected success")

  test(s"Configurator - empty conf file - $MissingKeys validation error"):
    Configurator
      .validate(Map.empty)
      .attempt
      .map:
        case Left(error)   => assertEquals(MissingKeys, error.getMessage)
        case Right(result) => fail("Unexpected success")

  test(s"Configurator - bogus input dir value - $InputDirectoryDoesntExist validation error"):
    Configurator
      .validate(fullConfigMap + (Keys.InputDir -> "fhaiufspfada"))
      .attempt
      .map:
        case Left(error)   => assertEquals(InputDirectoryDoesntExist, error.getMessage)
        case Right(result) => fail("Unexpected success")

  test(s"Configurator - bogus output dir value - $OutputDirectoryDoesntExist validation error"):
    Configurator
      .validate(fullConfigMap + (Keys.OutputDir -> "gjdkghaldhghg"))
      .attempt
      .map:
        case Left(error)   => assertEquals(OutputDirectoryDoesntExist, error.getMessage)
        case Right(result) => fail("Unexpected success")

  private val validConfigGen =
    for
      inputFolder <- Gen.alphaNumStr.suchThat(_.nonEmpty)
      outputFolder <- Gen.alphaNumStr.suchThat(_.nonEmpty)
      addTemplate <- Gen.alphaNumStr.suchThat(_.nonEmpty)
      subtractTemplate <- Gen.alphaNumStr.suchThat(_.nonEmpty)
    yield (inputFolder, outputFolder, addTemplate, subtractTemplate)

  property("Configurator - arbitrary alpha numeric values - passed to the object"):
    forAll(validConfigGen) { case (inputFolder, outputFolder, addTemplate, subtractTemplate) =>
      val config = Configurator.createConfiguration(
        homeDir,
        Map(
          Keys.InputDir -> inputFolder,
          Keys.OutputDir -> outputFolder,
          Keys.WorkOrderAddTemplate -> addTemplate,
          Keys.WorkOrderSubtractTemplate -> subtractTemplate,
        ),
      )

      assertEquals(config.inputDir.toString, inputFolder)
      assertEquals(config.outputDir.toString, outputFolder)
      assertEquals(config.homeDir, homeDir)
      assert(config.workOrderAddTemplate == addTemplate)
      assert(config.workOrderSubtractTemplate == subtractTemplate)
    }
