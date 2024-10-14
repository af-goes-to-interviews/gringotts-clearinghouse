package com.gringotts.common

object Constants:
  object Configuration:
    val fileLocationEnvVar = "CONFIG_PATH"
    val countKeys = 3
    val keyInputFolder = "INPUT_FOLDER"
    val keyOutputFolder = "OUTPUT_FOLDER"
    val keyWorkOrderTemplate = "WORK_ORDER_TEMPLATE"

  object ExceptionMessage:
    val missingEnvVar = s"Environment variable ${Configuration.fileLocationEnvVar} is not set!"
    val missingKeys = s"Mandatory keys are missing from ${Configuration.fileLocationEnvVar}!"
    val inputFolderDoesntExist = s"${Configuration.keyInputFolder} doesn't point to a valid folder!"
    val outputFolderDoesntExist = s"${Configuration.keyOutputFolder} doesn't point to a valid folder!"