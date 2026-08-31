package com.gringotts.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Constants:
  object Configuration:
    val fileLocationEnvVar = "GRINGOTTS_CH_CONFIG_PATH"
    val countKeys = 4

    object Keys:
      val inputFolder = "INPUT_FOLDER"
      val outputFolder = "OUTPUT_FOLDER"
      val workOrderAddTemplate = "WORK_ORDER_ADD_GOLD_TEMPLATE"
      val workOrderSubtractTemplate = "WORK_ORDER_SUBTRACT_GOLD_TEMPLATE"

    object ExceptionMessages:
      val missingEnvVar = s"Environment variable ${Configuration.fileLocationEnvVar} is not set!"
      val missingKeys = s"Mandatory keys are missing from ${Configuration.fileLocationEnvVar}!"
      val inputFolderDoesntExist = s"${Keys.inputFolder} doesn't point to a valid folder!"
      val outputFolderDoesntExist = s"${Keys.outputFolder} doesn't point to a valid folder!"

  object Transformation:
    object Patterns:
      def outputFileNamePattern(today: LocalDate, vaultId: Int) =
        s"${today.format(DateTimeFormatter.ofPattern("dd-MM-YYYY"))}_vault_$vaultId.work_order"
      def summaryFileNamePattern(today: LocalDate) =
        s"${today.format(DateTimeFormatter.ofPattern("dd-MM-YYYY"))}.summary"
      def summaryFileContentPattern(countVaults: Int, vaultsOrder: String) =
        s"$countVaults vault(s) to visit:\n$vaultsOrder"
      val keyAmount = "{{amount}}"
      val keyVaultId = "{{vaultId}}"

    object Fields:
      val credit = "Credit"
      val debit = "Debit"
      val udf = "UDF"

    object ExceptionMessages:
      val not2rows = "The input file doesn't contain 2 rows!"
      val headerAndContentFields =
        "The header and the content rows don't have the same number of fields!"

      def missingField(field: String) = s"The header doesn't contain the '$field' field!'"
      val noDebit = missingField(Fields.debit)
      val noCredit = missingField(Fields.credit)
      val noUdf = missingField(Fields.udf)

      def invalidValue(field: String, kind: String) =
        s"The value for the '$field' field is invalid ($kind was expected)!"
      val invalidDebit = invalidValue(Fields.debit, "a decimal")
      val invalidCredit = invalidValue(Fields.credit, "a decimal")
      val invalidUdf = invalidValue(Fields.udf, "an integer")

      def genericValidationFailure(path: String, msg: String) =
        s"Validation failed for file path=$path with problem=$msg"
