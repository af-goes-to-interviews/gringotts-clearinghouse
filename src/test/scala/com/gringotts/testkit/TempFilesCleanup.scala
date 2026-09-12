package com.gringotts.testkit

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

trait TempFilesCleanup:
  def deleteSilently(path: Path): Unit =
    try Files.deleteIfExists(path)
    catch case e: IOException => e.printStackTrace()
