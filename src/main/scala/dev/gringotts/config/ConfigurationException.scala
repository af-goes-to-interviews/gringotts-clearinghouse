package dev.gringotts.config

class ConfigurationException(message: String) extends RuntimeException(message)

object ConfigurationException:
  val MissingKeys = s"Mandatory keys are missing from ${Configuration.FileLocationEnvVar}!"
  val InputDirectoryDoesntExist = s"${Configuration.Keys.InputDir} doesn't point to a valid folder!"
  val OutputDirectoryDoesntExist = s"${Configuration.Keys.OutputDir} doesn't point to a valid folder!"
