package com.gringotts

import cats.effect.ExitCode
import com.gringotts.testkit.TempFilesCleanup
import munit.CatsEffectSuite

import java.nio.file.Files
import java.nio.file.Path
import scala.collection.mutable.ArrayBuffer

class GringottsClearinghouseTestsSuite extends CatsEffectSuite, TempFilesCleanup:
  private val temporaryFilesPaths = ArrayBuffer.empty[Path]

  private def createTempFile(content: String): Path =
    val tempFile = Files.createTempFile("gringotts_clearinghouse_test_", ".txt")
    Files.write(tempFile, content.getBytes)
    temporaryFilesPaths += tempFile

    tempFile

  test("No config CLI flag"):
    GringottsClearinghouse
      .run(List.empty[String])
      .map: exitCode =>
        assertEquals(exitCode, ExitCode.Error)

  test("Incomplete config CLI flag"):
    GringottsClearinghouse
      .run(List("--config"))
      .map: exitCode =>
        assertEquals(exitCode, ExitCode.Error)

  test("Success - minimalist"):
    GringottsClearinghouse
      .run(
        List(
          "--config",
          createTempFile("""INPUT_FOLDER=/tmp
                           |OUTPUT_FOLDER=/tmp
                           |WORK_ORDER_ADD_GOLD_TEMPLATE=ccc
                           |WORK_ORDER_SUBTRACT_GOLD_TEMPLATE=ddd""".stripMargin).toString,
        ),
      )
      .map: exitCode =>
        assertEquals(exitCode, ExitCode.Success)

  override def afterAll(): Unit =
    temporaryFilesPaths.foreach(deleteSilently)

    super.afterAll()
