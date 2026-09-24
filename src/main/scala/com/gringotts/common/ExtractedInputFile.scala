package com.gringotts.common

import com.gringotts.common.exceptions.ExtractionException

import java.nio.file.Path

case class ExtractedInputFile(path: Path, content: Either[ExtractionException, List[String]])
