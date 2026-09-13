package com.gringotts

import cats.effect.ExitCode
import com.gringotts.testkit.TempFilesCleanup
import munit.CatsEffectSuite

import java.nio.file.Files
import java.nio.file.Path
import scala.compiletime.uninitialized
import scala.util.Using

class GringottsClearinghouseTestsSuite extends CatsEffectSuite, TempFilesCleanup, TempConfCreate:
  private var homeDir: Path = uninitialized

  override def beforeAll(): Unit =
    homeDir = Files.createTempDirectory("gringotts_clearinghouse")

    super.beforeAll()

  test("No homeDir sys property flag"):
    System.clearProperty(GringottsClearinghouse.HomeDir)

    GringottsClearinghouse
      .run(List.empty[String])
      .map: exitCode =>
        assertEquals(exitCode, ExitCode.Error)

  test("Success - minimalist"):
    System.setProperty(GringottsClearinghouse.HomeDir, homeDir.toString)

    writeConfFile(
      homeDir,
      """INPUT_FOLDER=/tmp
        |OUTPUT_FOLDER=/tmp
        |WORK_ORDER_ADD_GOLD_TEMPLATE=ccc
        |WORK_ORDER_SUBTRACT_GOLD_TEMPLATE=ddd""".stripMargin,
    )

    GringottsClearinghouse
      .run(
        List(
          "--homeDir",
          homeDir.toString,
        ),
      )
      .map: exitCode =>
        assertEquals(exitCode, ExitCode.Success)

  override def afterAll(): Unit =
    Using.resource(Files.list(homeDir)): paths =>
      paths.forEach(deleteSilently)

    deleteSilently(homeDir)

    super.afterAll()
