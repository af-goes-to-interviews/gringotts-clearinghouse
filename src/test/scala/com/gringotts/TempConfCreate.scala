package com.gringotts

import java.nio.file.Files
import java.nio.file.Path

trait TempConfCreate:
  def writeConfFile(homeDir: Path, content: String): Path =
    val conf = homeDir.resolve(
      "gringotts-clearinghouse.conf",
    )

    Files.write(conf, content.getBytes)

    conf
