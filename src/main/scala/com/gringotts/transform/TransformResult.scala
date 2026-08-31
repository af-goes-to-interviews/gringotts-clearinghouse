package com.gringotts.transform

import com.gringotts.common.SimpleFileAbstraction

case class TransformResult(
    summaryFile: SimpleFileAbstraction,
    outputFiles: List[SimpleFileAbstraction],
)
