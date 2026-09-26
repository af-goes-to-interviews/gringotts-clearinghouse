package com.gringotts.pipeline.load

import cats.effect.IO
import com.gringotts.config.Configuration
import com.gringotts.domain.SimpleFileAbstraction
import com.gringotts.pipeline.State
import com.gringotts.pipeline.load.Loader
import com.gringotts.pipeline.transform.TransformResult
import com.gringotts.testkit.TempFilesTestsSuiteBase

import java.nio.file.Files
import java.time.Instant
import scala.compiletime.uninitialized

class LoaderTestsSuite extends TempFilesTestsSuiteBase:
  private var state: State = uninitialized
  private var config: Configuration = uninitialized

  override def beforeEach(context: BeforeEach): Unit =
    super.beforeEach(context)

    val stateDir = Files.createDirectory(homeDir.resolve("state"))
    val failedDir = Files.createDirectory(homeDir.resolve("failed"))

    state = State(123, Instant.ofEpochMilli(1), stateDir, failedDir)
    config =
      Configuration(homeDir, homeDir.resolve("input"), homeDir.resolve("output"), "Add {{amount}}", "Take {{amount}}")

    Files.createDirectory(state.progressDir)

  test("Load - 2 transactions - 2 work orders + 1 summary + directories cleaned"):
    val summary = SimpleFileAbstraction("this.summary.progress", "hello")
    val workOrders = List(
      SimpleFileAbstraction("1.work_order.progress", "howdy"),
      SimpleFileAbstraction("2.work_order.progress", "aloha"),
    )

    Files.writeString(state.progressDir.resolve("f1.in"), "something")
    Files.writeString(state.progressDir.resolve("f2.in"), "something")

    val transformResults = TransformResult(summary, workOrders)

    for
      _ <- Loader.load(state, config, transformResults)
      summaryContent <- IO.blocking(Files.readString(config.outputDir.resolve("this.summary")))
      order1Content <- IO.blocking(Files.readString(config.outputDir.resolve("1.work_order")))
      order2Content <- IO.blocking(Files.readString(config.outputDir.resolve("2.work_order")))
    yield
      assertEquals(summaryContent, "hello")
      assertEquals("howdy", order1Content)
      assertEquals("aloha", order2Content)
      assert(!Files.exists(state.progressDir))
      assert(Files.exists(state.successDir))
      assertEquals(Files.list(state.successDir).count(), 2L)
