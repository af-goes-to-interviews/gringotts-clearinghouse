package com.gringotts.common.exceptions

import com.gringotts.common.Configuration

class ConfigurationException(message: String) extends RuntimeException(message)

object ConfigurationException:
  val MissingEnvVar = s"Environment variable $Configuration.FileLocationEnvVar is not set!"
  val MissingKeys = s"Mandatory keys are missing from $Configuration.FileLocationEnvVar!"
  val InputFolderDoesntExist = s"$Configuration.Keys.InputFolder doesn't point to a valid folder!"
  val OutputFolderDoesntExist = s"$Configuration.Keys.OutputFolder doesn't point to a valid folder!"
