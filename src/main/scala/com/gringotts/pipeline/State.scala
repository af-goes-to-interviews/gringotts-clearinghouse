package com.gringotts.pipeline

import java.nio.file.Path
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

case class State(pid: Long, startedAt: Instant, stateDir: Path, failedDir: Path):
  val progressDir: Path = stateDir.resolve(s"progress_${pid}_${startedAt.toEpochMilli}")
  val successDir: Path = stateDir.resolve(s"success_${pid}_${startedAt.toEpochMilli}")

  val progressMarkerFileName: String = s"run_${pid}_${startedAt.toEpochMilli}.progress"
  val successMarkerFileName: String = s"run_${pid}_${startedAt.toEpochMilli}.success"

  val formattedStartDate: String =
    DateTimeFormatter.ofPattern("dd-MM-yyyy").format(startedAt.atZone(ZoneId.systemDefault()))
