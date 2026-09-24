package com.gringotts

import cats.effect.ExitCode
import com.gringotts.testkit.TempFilesTestsSuiteBase

import java.nio.file.Files
import java.nio.file.Paths
import scala.jdk.CollectionConverters.ListHasAsScala

class RecoveryScenariosTestsSuite extends TempFilesTestsSuiteBase:
  test(
    "Full run - " +
      "progress run marker + state/success dir + no input + no leftover progress - " +
      "run marker flipped to success + no usual processing",
  ):
    Files.createFile(homeDir.resolve("output").resolve("run_0_0.progress"))
    Files.createDirectories(homeDir.resolve(Paths.get("state", "success_0_0")))

    GringottsClearinghouse
      .run(List.empty[String])
      .map: exitCode =>
        val outputFiles = Files
          .list(homeDir.resolve("output"))
          .toList
          .asScala
          .map(_.getFileName.toString)
        assertEquals(exitCode, ExitCode.Success)
        assertEquals(outputFiles.size, 1)
        assertEquals(outputFiles.count(_.matches("run.*\\.success")), 1)

  test(
    "Full run - " +
      "progress run marker + leftover progress + no input + mess in output - " +
      "re-process leftovers",
  ):
    val outputDir = homeDir.resolve("output")
    Files.createFile(outputDir.resolve("run_0_0.progress"))
    val progressDir = Files.createDirectories(homeDir.resolve(Paths.get("state", "progress_0_0")))

    Files.write(
      progressDir.resolve("f1.in"),
      """Credit,Debit,UDF
        |0,1,10""".stripMargin.getBytes,
    )
    Files.write(
      progressDir.resolve("f2.in"),
      """Credit,Debit,UDF
        |20,5,33""".stripMargin.getBytes,
    )
    Files.write(outputDir.resolve("aaa.work_order.progress"), "something".getBytes)
    Files.write(outputDir.resolve("bbb.work_order.progress"), "something".getBytes)
    Files.write(outputDir.resolve("ccc.summary.progress"), "something".getBytes)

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
  test(
    "Full run - " +
      "progress run marker + leftover progress + new input + mess in output - " +
      "process the input and leftovers",
  ):
    val outputDir = homeDir.resolve("output")
    Files.createFile(outputDir.resolve("run_0_0.progress"))
    val progressDir = Files.createDirectories(homeDir.resolve(Paths.get("state", "progress_0_0")))

    Files.write(
      progressDir.resolve("f1.in"),
      """Credit,Debit,UDF
        |0,1,10""".stripMargin.getBytes,
    )
    Files.write(
      progressDir.resolve("f2.in"),
      """Credit,Debit,UDF
        |20,5,33""".stripMargin.getBytes,
    )
    Files.write(
      homeDir.resolve("input").resolve("new.in"),
      """Credit,Debit,UDF
        |56,89,11""".stripMargin.getBytes,
    )
    Files.write(outputDir.resolve("aaa.work_order.progress"), "something".getBytes)
    Files.write(outputDir.resolve("bbb.work_order.progress"), "something".getBytes)
    Files.write(outputDir.resolve("ccc.summary.progress"), "something".getBytes)

    GringottsClearinghouse
      .run(List.empty[String])
      .map: exitCode =>
        val outputFiles = Files
          .list(homeDir.resolve("output"))
          .toList
          .asScala
          .map(_.getFileName.toString)
        assertEquals(exitCode, ExitCode.Success)
        assertEquals(outputFiles.size, 5)
        assert(outputFiles.exists(_.matches("run.*\\.success")))
        assertEquals(outputFiles.count(_.endsWith(".summary")), 1)
        assertEquals(outputFiles.count(_.endsWith(".work_order")), 3)
