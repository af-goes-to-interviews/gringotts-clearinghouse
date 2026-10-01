package com.gringotts.pipeline.transform

import com.gringotts.domain.CoinsAmount
import com.gringotts.domain.CoinsAmount.CoinsAmount
import com.gringotts.domain.VaultId
import com.gringotts.domain.VaultId.VaultId
import com.gringotts.pipeline.transform.InvalidContentException
import com.gringotts.pipeline.transform.InvalidContentException.*
import com.gringotts.pipeline.transform.Transformer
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

  test("Validate - zero credit field - produces output"):
    val result = Transformer.validated(List("Credit,Debit,UDF", "0,2,3"))

    assert(result.isRight)

  test(s"Validate - no debit field - $NoDebit validation error"):
    val result = Transformer.validated(List("Credit,b,UDF", "1,2,3"))

    assertFailure(result, NoDebit)

  test("Validate - zero debit field - produces output"):
    val result = Transformer.validated(List("Credit,Debit,UDF", "4,0,3"))

    assert(result.isRight)

  test(s"Validate - no UDF field - $NoUdf validation error"):
    val result = Transformer.validated(List("Credit,Debit,c", "1,2,3"))

    assertFailure(result, NoUdf)

  test(s"Validate - zero UDF field - $InvalidUdf validation error"):
    val result = Transformer.validated(List("Credit,Debit,UDF", "5,2,0"))

    assertFailure(result, InvalidUdf)

  private val nonEmptyAlphaNumGen: Gen[String] =
    for
      letter <- Gen.alphaChar
      rest <- Gen.alphaNumStr
    yield s"$letter$rest"

  property("Validate - arbitrary positive integer credit field - produces output"):
    forAll(Gen.posNum[Int]): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"$amount,2,3"))

      assert(result.isRight)

  property(s"Validate - arbitrary alphanumeric credit field - $InvalidCredit validation error"):
    forAll(nonEmptyAlphaNumGen): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"$amount,2,3"))

      assertFailure(result, InvalidCredit)

  property(s"Validate - arbitrary negative integer credit field - $InvalidCredit validation error"):
    forAll(Gen.negNum[Int]): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"$amount,2,3"))

      assertFailure(result, InvalidCredit)

  property(s"Validate - arbitrary positive float credit field - $InvalidCredit validation error"):
    forAll(Gen.posNum[Float]): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"$amount,2,3"))

      assertFailure(result, InvalidCredit)

  property("Validate - arbitrary positive integer debit field - produces output"):
    forAll(Gen.posNum[Int]): amount =>
      val result = Transformer.validated(List(s"Credit,Debit,UDF", s"1,$amount,3"))

      assert(result.isRight)

  property(s"Validate - arbitrary negative integer debit field - $InvalidDebit validation error"):
    forAll(Gen.negNum[Int]): amount =>
      val result = Transformer.validated(List(s"Credit,Debit,UDF", s"1,$amount,3"))

      assertFailure(result, InvalidDebit)

  property(s"Validate - arbitrary alphanumeric debit field - $InvalidDebit validation error"):
    forAll(nonEmptyAlphaNumGen): amount =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"1,$amount,3"))

      assertFailure(result, InvalidDebit)

  property(s"Validate - arbitrary float debit field - $InvalidDebit validation error"):
    forAll(Gen.posNum[Float]): amount =>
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

  property(s"Validate - arbitrary float UDF field - $InvalidUdf validation error"):
    forAll(Gen.posNum[Float]): vaultId =>
      val result = Transformer.validated(List("Credit,Debit,UDF", s"1,2,$vaultId"))

      assertFailure(result, InvalidUdf)

  test("Aggregate - valid transactions - produces output"):
    val dummyPath = Paths.get("/tmp")

    val result = Transformer.aggregated(
      List(
        (dummyPath, (VaultId(1), CoinsAmount(20))),
        (dummyPath, (VaultId(1), CoinsAmount(-20))),
        (dummyPath, (VaultId(10), CoinsAmount(150))),
        (dummyPath, (VaultId(20), CoinsAmount(23))),
        (dummyPath, (VaultId(20), CoinsAmount(-300))),
      ),
    )

    assertEquals(result.size, 2)
    assert(result.keySet == Set(VaultId(10), VaultId(20)))
    assertEquals(result(VaultId(10)), CoinsAmount(150))
    assertEquals(result(VaultId(20)), CoinsAmount(-277))

  def assertFailure(either: Either[InvalidContentException, (VaultId, CoinsAmount)], msg: String): Unit =
    either match
      case Left(exc: InvalidContentException) => assertEquals(exc.getMessage, msg)
      case Right(_)                           => fail("Expected an InvalidContentException")
