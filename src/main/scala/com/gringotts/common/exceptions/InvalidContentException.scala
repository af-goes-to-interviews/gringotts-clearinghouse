package com.gringotts.common.exceptions

import com.gringotts.transform.Transformer.Fields

class InvalidContentException(message: String) extends RuntimeException(message)

object InvalidContentException:
  val Not2rows = "The input file doesn't contain 2 rows"
  val HeaderAndContentFields =
    "The header and the content rows don't have the same number of fields"

  private def missingField(field: String) = s"The header doesn't contain the '$field' field"

  val NoDebit: String = missingField(Fields.Debit)
  val NoCredit: String = missingField(Fields.Credit)
  val NoUdf: String = missingField(Fields.Udf)

  private def invalidValue(field: String, kind: String) =
    s"The value for the '$field' field is invalid ($kind was expected)"

  val InvalidDebit: String = invalidValue(Fields.Debit, "a positive integer")
  val InvalidCredit: String = invalidValue(Fields.Credit, "a positive integer")
  val InvalidUdf: String = invalidValue(Fields.Udf, "a positive integer")

  def genericValidationFailure(path: String, msg: String) =
    s"Validation failed for file path=$path with problem=$msg"
