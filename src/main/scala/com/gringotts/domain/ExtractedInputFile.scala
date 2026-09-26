package com.gringotts.domain

import com.gringotts.pipeline.extract.ExtractionException

import java.nio.file.Path

case class ExtractedInputFile(path: Path, content: Either[ExtractionException, List[String]])
