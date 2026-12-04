package dev.gringotts.pipeline.transform

import dev.gringotts.domain.SimpleFileAbstraction

case class TransformResult(
    summaryFile: SimpleFileAbstraction,
    outputFiles: List[SimpleFileAbstraction],
)
