package com.gringotts.pipeline.transform

import com.gringotts.config.Configuration
import com.gringotts.domain.ExtractedInputFile
import com.gringotts.pipeline.State
import com.gringotts.pipeline.extract.ExtractionException
import com.gringotts.pipeline.transform.Transformer
import com.gringotts.testkit.TempFilesTestsSuiteBase

import java.nio.file.Files
import java.nio.file.Paths
import java.time.Instant

class TransformerTestsSuite extends TempFilesTestsSuiteBase:
  private val config: Configuration =
    Configuration(Paths.get("/tmp"), Paths.get("/tmp"), Paths.get("/tmp"), "Add {{amount}}", "Take {{amount}}")
  private val state: State = State(123, Instant.ofEpochMilli(1), Paths.get("/"), Paths.get("/"))

  test("Transform - no input - produces only summary"):
    Transformer
      .transform(state, config, List.empty)
      .map: result =>
        assert(result.outputFiles.isEmpty)
        assertEquals(result.summaryFile.name, s"${state.formattedStartDate}.summary.progress")
        assert(result.summaryFile.content.contains("0 vault"))

  test("Transform - 1 input file - produces 1 work order + 1 summary"):
    val trans = ExtractedInputFile(Paths.get("/tmp"), Right(List("Credit,Debit,UDF", "0,5,123")))

    Transformer
      .transform(state, config, List(trans))
      .map: result =>
        assertEquals(result.outputFiles.size, 1)
        assertEquals(result.outputFiles.head.name, s"${state.formattedStartDate}_vault_123.work_order.progress")
        assertEquals(result.outputFiles.head.content, "Take 5 knuts")
        assertEquals(result.summaryFile.name, s"${state.formattedStartDate}.summary.progress")
        assert(result.summaryFile.content.contains("1 vault"))

  test("Transform - input file with amount 0 - produces only summary"):
    val trans = ExtractedInputFile(Paths.get("/tmp"), Right(List("Credit,Debit,UDF", "10,10,123")))

    Transformer
      .transform(state, config, List(trans))
      .map: result =>
        assertEquals(result.summaryFile.name, s"${state.formattedStartDate}.summary.progress")
        assert(result.summaryFile.content.contains("0 vault"))
        assert(result.outputFiles.isEmpty)

  private def customStateWithProgress(fns: String*): State =
    val prgDir = Files.createDirectories(homeDir.resolve(Paths.get("state", "progress_123_1")))
    val failedDir = Files.createDirectory(homeDir.resolve(Paths.get("state", "failed")))

    fns.foreach: fn =>
      Files.write(prgDir.resolve(fn), "something".getBytes)

    State(123L, Instant.ofEpochMilli(1), homeDir.resolve("state"), failedDir)

  test("Transform - 1 valid + 1 invalid input files - produces 1 work order + 1 summary"):
    val customState = customStateWithProgress("success.in", "fail.in")
    val successTrans =
      ExtractedInputFile(customState.progressDir.resolve("success.in"), Right(List("Credit,Debit,UDF", "10,5,123")))
    val failedTrans =
      ExtractedInputFile(customState.progressDir.resolve("fail.in"), Left(ExtractionException("something")))

    Transformer
      .transform(customState, config, List(successTrans, failedTrans))
      .map: result =>
        assertEquals(result.outputFiles.size, 1)
        assertEquals(result.outputFiles.head.name, s"${state.formattedStartDate}_vault_123.work_order.progress")
        assertEquals(result.outputFiles.head.content, "Add 5 knuts")
        assertEquals(result.summaryFile.name, s"${state.formattedStartDate}.summary.progress")
        assert(result.summaryFile.content.contains("1 vault"))
        assert(Files.exists(customState.failedDir.resolve("fail.in")))

  test("Transform - 2 invalid input files - produces only summary + moves files to failed"):
    val customState = customStateWithProgress("fail1.in", "fail2.in")
    val failedTrans1 =
      ExtractedInputFile(customState.progressDir.resolve("fail1.in"), Left(ExtractionException("something 1")))
    val failedTrans2 =
      ExtractedInputFile(customState.progressDir.resolve("fail2.in"), Right(List("Credit,Debit,UDF", "10,10")))

    Transformer
      .transform(customState, config, List(failedTrans1, failedTrans2))
      .map: result =>
        assert(result.outputFiles.isEmpty)
        assertEquals(result.summaryFile.name, s"${state.formattedStartDate}.summary.progress")
        assert(result.summaryFile.content.contains("0 vault"))
        assert(Files.exists(customState.failedDir.resolve("fail1.in")))
        assert(Files.exists(customState.failedDir.resolve("fail2.in")))
