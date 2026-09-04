package com.gringotts

import com.gringotts.common.Constants.Transformation.ExceptionMessages
import com.gringotts.common.exceptions.InvalidContentException
import com.gringotts.transform.Transformer
import munit.FunSuite
import munit.ScalaCheckSuite
import org.scalacheck.Gen
import org.scalacheck.Prop.forAll

class PlainTransformerSuite extends ScalaCheckSuite:
  private val nonEmptyAlphaNumGen: Gen[String] =
    for
      letter <- Gen.alphaChar
      rest <- Gen.alphaNumStr
    yield s"$letter$rest"

  test("Validate - failure - empty content") {
    val result = Transformer.validated("")

    assertFailure(result, ExceptionMessages.not2rows)
  }

  test("Validate - failure - different number of fields"):
    val result = Transformer.validated("""
                                         |a,b,c
                                         |1
                                         |""".stripMargin)

    assertFailure(result, ExceptionMessages.headerAndContentFields)

  test("Validate - failure - no credit field"):
    val result = Transformer.validated("""
                                         |a,Debit,UDF
                                         |1,2,3
                                         |""".stripMargin)

    assertFailure(result, ExceptionMessages.noCredit)

  test("Validate - failure - no debit field"):
    val result = Transformer.validated("""
                                         |Credit,b,UDF
                                         |1,2,3
                                         |""".stripMargin)

    assertFailure(result, ExceptionMessages.noDebit)

  test("Validate - failure - no UDF field"):
    val result = Transformer.validated("""
                                         |Credit,Debit,c
                                         |1,2,3
                                         |""".stripMargin)

    assertFailure(result, ExceptionMessages.noUdf)

  property("Validate - success - decimal credit field"):
    forAll(Gen.posNum[BigDecimal]) { amount =>
      val result = Transformer.validated(s"""
                                            |Credit,Debit,UDF
                                            |$amount,2,3
                                            |""".stripMargin)

      assert(result.isRight)
    }

  property("Validate - failure - alphanumeric credit field"):
    forAll(nonEmptyAlphaNumGen) { amount =>
      val result = Transformer.validated(s"""
                                            |Credit,Debit,UDF
                                            |$amount,2,3
                                            |""".stripMargin)

      assertFailure(result, ExceptionMessages.invalidCredit)
    }

  property("Validate - success - decimal debit field"):
    forAll(Gen.posNum[BigDecimal]) { amount =>
      val result = Transformer.validated(s"""
                                            |Credit,Debit,UDF
                                            |1,$amount,3
                                            |""".stripMargin)

      assert(result.isRight)
    }

  property("Validate - failure - alphanumeric debit field"):
    forAll(nonEmptyAlphaNumGen) { amount =>
      val result = Transformer.validated(s"""
                                            |Credit,Debit,UDF
                                            |1,$amount,3
                                            |""".stripMargin)

      assertFailure(result, ExceptionMessages.invalidDebit)
    }
  property("Validate - success - integer UDF field"):
    forAll(Gen.posNum[Int]) { vaultId =>
      val result = Transformer.validated(s"""
                                            |Credit,Debit,UDF
                                            |1,2,$vaultId
                                            |""".stripMargin)

      assert(result.isRight)
    }

  property("Validate - failure - alphanumeric UDF field"):
    forAll(nonEmptyAlphaNumGen) { vaultId =>
      val result = Transformer.validated(s"""
                                            |Credit,Debit,UDF
                                            |1,2,$vaultId
                                            |""".stripMargin)

      assertFailure(result, ExceptionMessages.invalidUdf)
    }

  def assertFailure(either: Either[InvalidContentException, (Int, BigDecimal)], msg: String): Unit =
    either match
      case Left(exc: InvalidContentException) => assertEquals(exc.getMessage, msg)
      case Right(_)                           => fail("Expected an InvalidContentException")
