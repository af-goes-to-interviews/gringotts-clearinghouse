package dev.gringotts.config

import java.nio.file.Path

case class Configuration(
    homeDir: Path,
    inputDir: Path,
    outputDir: Path,
    workOrderAddTemplate: String,
    workOrderSubtractTemplate: String,
)

object Configuration:
  val FileLocationEnvVar = "GRINGOTTS_CH_CONFIG_PATH"
  val CountKeys = 4

  object Keys:
    val InputDir = "INPUT_DIR"
    val OutputDir = "OUTPUT_DIR"
    val WorkOrderAddTemplate = "WORK_ORDER_ADD_COINS_TEMPLATE"
    val WorkOrderSubtractTemplate = "WORK_ORDER_SUBTRACT_COINS_TEMPLATE"
