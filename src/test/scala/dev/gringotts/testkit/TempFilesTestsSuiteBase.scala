package dev.gringotts.testkit

import cats.effect.IO
import munit.CatsEffectSuite
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import scala.compiletime.uninitialized
import scala.jdk.CollectionConverters.ListHasAsScala
import scala.util.Using

abstract class TempFilesTestsSuiteBase extends CatsEffectSuite:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
  protected var homeDir: Path = uninitialized

  override def beforeEach(context: BeforeEach): Unit =
    homeDir = Files.createTempDirectory("gringotts_clearinghouse")
    System.setProperty("gringotts-clearinghouse.homeDir", homeDir.toString)

    val inputDir = Files.createDirectory(homeDir.resolve("input"))
    val outputDir = Files.createDirectory(homeDir.resolve("output"))

    writeConfFile(
      homeDir,
      s"""INPUT_DIR=$inputDir
         |OUTPUT_DIR=$outputDir
         |WORK_ORDER_ADD_COINS_TEMPLATE=Hello, add {{amount}} to vault {{vaultId}}
         |WORK_ORDER_SUBTRACT_COINS_TEMPLATE=Howdy, take {{amount}} out from vault {{vaultId}}""".stripMargin,
    )

  override def afterEach(context: AfterEach): Unit =
    Using.resource(Files.walk(homeDir)): paths =>
      paths.toList.asScala.reverse.foreach(Files.delete)

    System.clearProperty("gringotts-clearinghouse.homeDir")

  protected def writeConfFile(dir: Path, content: String): Unit =
    Files.write(
      dir.resolve("gringotts-clearinghouse.conf"),
      content.getBytes,
    )
