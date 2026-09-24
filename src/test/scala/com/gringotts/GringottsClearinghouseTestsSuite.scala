package com.gringotts

import cats.effect.ExitCode
import com.gringotts.testkit.TempFilesTestsSuiteBase

import java.nio.file.Files
import java.nio.file.Paths
import scala.jdk.CollectionConverters.ListHasAsScala

class GringottsClearinghouseTestsSuite extends TempFilesTestsSuiteBase:
  test("Full run - no homeDir sys property flag - error exit code"):
    System.clearProperty("gringotts-clearinghouse.homeDir")

    GringottsClearinghouse
      .run(List.empty[String])
      .map: exitCode =>
        assertEquals(exitCode, ExitCode.Error)

  test(
    "Full run - homeDir sys property flag + valid config - output files ok + success exit code + success run marker",
  ):
    Files.write(
      homeDir.resolve(Paths.get("input", "f1.in")),
      """Credit,Debit,UDF
        |0,1,10""".stripMargin.getBytes,
    )
    Files.write(
      homeDir.resolve(Paths.get("input", "f2.in")),
      """Credit,Debit,UDF
        |20,5,33""".stripMargin.getBytes,
    )

    GringottsClearinghouse
      .run(List.empty[String])
      .map: exitCode =>
        val outputFiles = Files
          .list(homeDir.resolve("output"))
          .toList
          .asScala
          .map(_.getFileName.toString)
        assertEquals(exitCode, ExitCode.Success)
        assertEquals(outputFiles.size, 4)
        assert(outputFiles.exists(_.matches("run.*\\.success")))
        assertEquals(outputFiles.count(_.endsWith(".summary")), 1)
        assertEquals(outputFiles.count(_.endsWith(".work_order")), 2)
