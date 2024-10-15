package com.gringotts.common

import com.gringotts.common.Constants.Configuration.Keys

object Constants:
  object Configuration:
    val fileLocationEnvVar = "CONFIG_PATH"
    val countKeys = 3

    object Keys:
      val keyInputFolder = "INPUT_FOLDER"
      val keyOutputFolder = "OUTPUT_FOLDER"
      val keyWorkOrderTemplate = "WORK_ORDER_TEMPLATE"


  object ExceptionMessage:
    val missingEnvVar = s"Environment variable ${Configuration.fileLocationEnvVar} is not set!"
    val missingKeys = s"Mandatory keys are missing from ${Configuration.fileLocationEnvVar}!"
    val inputFolderDoesntExist = s"${Keys.keyInputFolder} doesn't point to a valid folder!"
    val outputFolderDoesntExist = s"${Keys.keyOutputFolder} doesn't point to a valid folder!"