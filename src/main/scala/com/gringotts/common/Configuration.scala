package com.gringotts.common

case class Configuration(
    inputFolder: String,
    outputFolder: String,
    workOrderAddTemplate: String,
    workOrderSubtractTemplate: String,
)

object Configuration:
  val FileLocationEnvVar = "GRINGOTTS_CH_CONFIG_PATH"
  val CountKeys = 4

  object Keys:
    val InputFolder = "INPUT_FOLDER"
    val OutputFolder = "OUTPUT_FOLDER"
    val WorkOrderAddTemplate = "WORK_ORDER_ADD_GOLD_TEMPLATE"
    val WorkOrderSubtractTemplate = "WORK_ORDER_SUBTRACT_GOLD_TEMPLATE"
