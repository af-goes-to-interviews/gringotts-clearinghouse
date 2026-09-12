package com.gringotts

import cats.effect.IO
import com.gringotts.common.Configuration
import com.gringotts.common.SimpleFileAbstraction
import com.gringotts.load.Loader
import com.gringotts.testkit.TempFilesCleanup
import com.gringotts.transform.TransformResult
import munit.CatsEffectSuite
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Files
import java.nio.file.Path
import scala.compiletime.uninitialized
import scala.util.Using

class LoaderTestsSuite extends CatsEffectSuite, TempFilesCleanup:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  var outputDir: Path = uninitialized

  override def beforeAll(): Unit =
    outputDir = Files.createTempDirectory("gringotts-clearinghouse_test-output")

  test("Load - success"):
    val config = Configuration("", outputDir.toString, "", "")
    val summary = SimpleFileAbstraction("summary.out", "hello")
    val workOrders = List(SimpleFileAbstraction("1.out", "howdy"), SimpleFileAbstraction("2.out", "aloha"))
    val transformResults = TransformResult(summary, workOrders)

    for
      _ <- Loader.load(transformResults, config)
      summaryContent <- IO.blocking(Files.readString(outputDir.resolve(summary.name)))
      order1Content <- IO.blocking(Files.readString(outputDir.resolve(workOrders(0).name)))
      order2Content <- IO.blocking(Files.readString(outputDir.resolve(workOrders(1).name)))
    yield
      assertEquals(summaryContent, "hello")
      assertEquals("howdy", order1Content)
      assertEquals("aloha", order2Content)

  override def afterAll(): Unit =
    Using.resource(Files.list(outputDir)): paths =>
      paths.forEach(deleteSilently)

    deleteSilently(outputDir)
