package com.gringotts.pipeline.transform

import com.gringotts.domain.SimpleFileAbstraction

case class TransformResult(
    summaryFile: SimpleFileAbstraction,
    outputFiles: List[SimpleFileAbstraction],
)
