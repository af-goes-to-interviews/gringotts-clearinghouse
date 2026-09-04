//package com.gringotts
//
//import cats.effect.IO
//import cats.effect.testing.scalatest.AsyncIOSpec
//import com.gringotts.common.Constants
//import com.gringotts.common.Constants.Configuration.{ ExceptionMessages, Keys }
//import com.gringotts.common.exceptions.ConfigurationException
//import com.gringotts.config.Configurator
//import org.scalatest.BeforeAndAfterAll
//import org.scalatest.funsuite.AsyncFunSuite
//import org.typelevel.log4cats.SelfAwareStructuredLogger
//import org.typelevel.log4cats.slf4j.Slf4jLogger
//
//import java.nio.file.{ Files, Paths }
//import scala.collection.mutable.ArrayBuffer
//
//class ConfiguratorTestsSuite extends AsyncFunSuite with AsyncIOSpec with BeforeAndAfterAll:
//  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
//  private val temporaryFilesPaths = ArrayBuffer.empty[String]
//
//  private def createTempFile(content: String): String =
//    val tempFile = Files.createTempFile("gringotts_clearinghouse_test_", ".txt")
//    Files.write(tempFile, content.getBytes)
//    temporaryFilesPaths += tempFile.toString
//
//    tempFile.toString
//
//  private def fullConfigMap =
//    val input = Files.createTempDirectory("gringotts_clearinghouse_input").toString
//    val output = Files.createTempDirectory("gringotts_clearinghouse_output").toString
//    temporaryFilesPaths += input
//    temporaryFilesPaths += output
//
//    Map(
//      Keys.inputFolder -> input,
//      Keys.outputFolder -> output,
//      Keys.workOrderAddTemplate -> "placeholder 1",
//      Keys.workOrderSubtractTemplate -> "placeholder 2",
//    )
//
//  test("Parse - success") {
//    val configFilePath = createTempFile("""thing=hello
//                                          |
//                                          |=nope
//                                          |not-this-one    =
//                                          |# some comment
//                                          |  ### another comment
//                                          | anotherThing =   anotherHello
//                                          |""".stripMargin)
//
//    Configurator
//      .parse(configFilePath)
//      .asserting(result =>
//        assert(result.keySet.size == 2)
//        assert(result.get("thing").contains("hello"))
//        assert(result.get("anotherThing").contains("anotherHello")),
//      )
//  }
//
//  test("Validate - success") {
//    Configurator.validate(fullConfigMap).assertNoException
//  }
//
//  test("Validate - failure - not all keys are present") {
//    Configurator
//      .validate(Map.empty)
//      .assertThrowsWithMessage[ConfigurationException](ExceptionMessages.missingKeys)
//  }
//
//  test("Validate - failure - input folder doesn't exist") {
//    Configurator
//      .validate(fullConfigMap + (Keys.inputFolder -> "fhaiufspfada"))
//      .assertThrowsWithMessage[ConfigurationException](ExceptionMessages.inputFolderDoesntExist)
//  }
//
//  test("Validate - failure - output folder doesn't exist") {
//    Configurator
//      .validate(fullConfigMap + (Keys.outputFolder -> "gjdkghaldhghg"))
//      .assertThrowsWithMessage[ConfigurationException](ExceptionMessages.outputFolderDoesntExist)
//  }
//
//  test("Create - success") {
//    val config = Configurator.createConfiguration(
//      Map(
//        Keys.inputFolder -> "input",
//        Keys.outputFolder -> "output",
//        Keys.workOrderAddTemplate -> "template 1",
//        Keys.workOrderSubtractTemplate -> "template 2",
//      ),
//    )
//
//    assert(config.inputFolder == "input")
//    assert(config.outputFolder == "output")
//    assert(config.workOrderAddTemplate == "template 1")
//    assert(config.workOrderSubtractTemplate == "template 2")
//  }
//
//  override def afterAll(): Unit =
//    temporaryFilesPaths.foreach(path => Files.deleteIfExists(Paths.get(path)))
//
//    super.afterAll()
