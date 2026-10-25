package dev.gringotts.domain

import dev.gringotts.pipeline.extract.ExtractionException
import java.nio.file.Path

case class ExtractedInputFile(path: Path, content: Either[ExtractionException, List[String]])
