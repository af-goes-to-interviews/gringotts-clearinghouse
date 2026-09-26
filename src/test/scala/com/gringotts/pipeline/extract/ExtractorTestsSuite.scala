package com.gringotts.pipeline.extract

import com.gringotts.config.Configuration
import com.gringotts.pipeline.State
import com.gringotts.pipeline.extract.Extractor
import com.gringotts.testkit.TempFilesTestsSuiteBase

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.Instant
import scala.compiletime.uninitialized
import scala.jdk.CollectionConverters
import scala.jdk.CollectionConverters.ListHasAsScala
import scala.util.Using

class ExtractorTestsSuite extends TempFilesTestsSuiteBase:
  private var state: State = uninitialized
  private var config: Configuration = uninitialized

  override def beforeEach(context: BeforeEach): Unit =
    super.beforeEach(context)

    val stateDir = Files.createDirectory(homeDir.resolve("state"))
    val failedDir = Files.createDirectory(homeDir.resolve("failed"))

    state = State(123, Instant.ofEpochMilli(1), stateDir, failedDir)
    config = Configuration(homeDir, homeDir.resolve("input"), Paths.get("/tmp"), "Add {{amount}}", "Take {{amount}}")

  test("Extract - no input files + no leftover progress - no output"):
    Extractor
      .extract(state, config)
      .map: result =>
        assert(result.isEmpty)

  test("Extract - input files + no leftover progress - produces output files"):
    Files.write(config.inputDir.resolve("f.in"), "something".getBytes)
    Files.write(config.inputDir.resolve("f.mystery"), "ignore me".getBytes)

    Extractor
      .extract(state, config)
      .map: result =>
        assertEquals(result.size, 1)
        assertEquals(result.head.path.getFileName.toString, "f.in")
        assert(result.head.content match
          case Left(_)  => false
          case Right(l) => l.nonEmpty)

  test("Extract - no input files + has leftover progress - produces output"):
    val oldProgress1Path = Files.createDirectory(state.stateDir.resolve("progress_0_0"))
    val oldProgress2Path = Files.createDirectory(state.stateDir.resolve("progress_00_00"))

    Files.write(oldProgress1Path.resolve("f11.in"), "1".getBytes)
    Files.write(oldProgress1Path.resolve("f12.in"), "2".getBytes)
    Files.write(oldProgress2Path.resolve("f21.in"), "3".getBytes)
    Files.write(oldProgress2Path.resolve("f22.in"), "4".getBytes)

    Extractor
      .extract(state, config)
      .map: result =>
        assertEquals(result.size, 4)
        assertEquals(result.map(_.path.getFileName.toString).sorted.mkString(","), "f11.in,f12.in,f21.in,f22.in")
        assert(result.forall(_.content match
          case Left(_)  => false
          case Right(l) => l.nonEmpty))

  test("Extract - input files + leftover progress - produces output from both sources"):
    val oldProgressPath = Files.createDirectory(state.stateDir.resolve("progress_0_0"))

    Files.write(oldProgressPath.resolve("f_old.in"), "1".getBytes)
    Files.write(config.inputDir.resolve("f.in"), "something".getBytes)

    Extractor
      .extract(state, config)
      .map: result =>
        assertEquals(result.size, 2)
        assertEquals(result.map(_.path.getFileName.toString).sorted.mkString(","), "f.in,f_old.in")
        assert(result.forall(_.content match
          case Left(_)  => false
          case Right(l) => l.nonEmpty))

  test("Extract - malformed input file - "):
    Files.write(config.inputDir.resolve("evil.in"), Array[Byte](0xc3.toByte, 0x28.toByte))

    Extractor
      .extract(state, config)
      .map: result =>
        assert(result.head.content.isLeft)

  test("Extract - input files + leftover progress - all files moved to progress dir"):
    val oldProgressPath = Files.createDirectory(state.stateDir.resolve("progress_0_0"))

    Files.write(oldProgressPath.resolve("f_old.in"), "1".getBytes)
    Files.write(config.inputDir.resolve("f.in"), "something".getBytes)

    Extractor
      .extract(state, config)
      .map: result =>
        assert(Files.exists(state.progressDir.resolve("f_old.in")))
        assert(Files.exists(state.progressDir.resolve("f.in")))

  override def afterEach(context: AfterEach): Unit =
    Using.resource(Files.walk(homeDir)): paths =>
      paths.toList.asScala.reverse.foreach(Files.delete)
