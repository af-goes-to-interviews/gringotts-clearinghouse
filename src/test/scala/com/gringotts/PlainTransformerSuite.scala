package com.gringotts

import com.gringotts.common.exceptions.InvalidContentException
import com.gringotts.common.exceptions.InvalidContentException.*
import com.gringotts.transform.Transformer
import munit.FunSuite
import munit.ScalaCheckSuite
import org.scalacheck.Gen
import org.scalacheck.Prop.forAll

import java.nio.file.Paths

class PlainTransformerSuite extends ScalaCheckSuite:
  test(s"Validate - empty input file - $Not2rows validation error"):
    val result = Transformer.validated(List.empty)

    assertFailure(result, Not2rows)

  test(s"Validate - invalid number of fields - $HeaderAndContentFields validation error"):
    val result = Transformer.validated(List("a,b,c", "1"))

    assertFailure(result, HeaderAndContentFields)

  test(s"Validate - no credit field - $NoCredit validation error"):
    val result = Transformer.validated(List("a,Debit,UDF", "1,2,3"))

    assertFailure(result, NoCredit)

  test(s"Validate - no debit field - $NoDebit validation error"):
    val result = Transformer.validated(List("Credit,b,UDF", "1,2,3"))

    assertFailure(result, NoDebit)

  test(s"Validate - no UDF field - $NoUdf validation error"):
    val result = Transformer.validated(List("Credit,Debit,c", "1,2,3"))

    assertFailure(result, NoUdf)

  private val nonEmptyAlphaNumGen: Gen[String] =
    for
      letter <- Gen.alphaChar
      rest <- Gen.alphaNumStr
    yield s"$letter$rest"

  property("Validate - arbitrary positive decimal credit field - produces output"):
    forAll(Gen.posNum[BigDecimal]): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"$amount,2,3"))

      assert(result.isRight)

  property(s"Validate - arbitrary alphanumeric credit field - $InvalidCredit validation error"):
    forAll(nonEmptyAlphaNumGen): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"$amount,2,3"))

      assertFailure(result, InvalidCredit)

  property(s"Validate - arbitrary negative decimal credit field - $InvalidCredit validation error"):
    forAll(Gen.negNum[BigDecimal]): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"$amount,2,3"))

      assertFailure(result, InvalidCredit)

  property("Validate - arbitrary positive decimal debit field - produces output"):
    forAll(Gen.posNum[BigDecimal]): amount =>
      val result = Transformer.validated(List(s"Credit,Debit,UDF", s"1,$amount,3"))

      assert(result.isRight)

  property(s"Validate - arbitrary negative decimal debit field - $InvalidDebit validation error"):
    forAll(Gen.negNum[BigDecimal]): amount =>
      val result = Transformer.validated(List(s"Credit,Debit,UDF", s"1,$amount,3"))

      assertFailure(result, InvalidDebit)

  property(s"Validate - arbitrary alphanumeric debit field - $InvalidDebit validation error"):
    forAll(nonEmptyAlphaNumGen): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"1,$amount,3"))

      assertFailure(result, InvalidDebit)

  property("Validate - arbitrary positive integer UDF field - produces output"):
    forAll(Gen.posNum[Int]): vaultId =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"1,2,$vaultId"))

      assert(result.isRight)

  property(s"Validate - arbitrary negative integer UDF field - $InvalidUdf validation error"):
    forAll(Gen.negNum[Int]): vaultId =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"1,2,$vaultId"))

      assertFailure(result, InvalidUdf)

  property(s"Validate - arbitrary alphanumeric UDF field - $InvalidUdf validation error"):
    forAll(nonEmptyAlphaNumGen): vaultId =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"1,2,$vaultId"))

      assertFailure(result, InvalidUdf)

  test("Aggregate - valid transactions - produces output"):
    val dummyPath = Paths.get("/tmp")

    val result = Transformer.aggregated(
      List(
        (dummyPath, (1, BigDecimal(5))),
        (dummyPath, (1, BigDecimal(-5))),
        (dummyPath, (10, BigDecimal(-5))),
        (dummyPath, (20, BigDecimal(5))),
      ),
    )

    assertEquals(result.size, 2)
    assert(result.keySet == Set(10, 20))
    assertEquals(result(10), BigDecimal(-5))
    assertEquals(result(20), BigDecimal(5))

  def assertFailure(either: Either[InvalidContentException, (Int, BigDecimal)], msg: String): Unit =
    either match
      case Left(exc: InvalidContentException) => assertEquals(exc.getMessage, msg)
      case Right(_)                           => fail("Expected an InvalidContentException")
