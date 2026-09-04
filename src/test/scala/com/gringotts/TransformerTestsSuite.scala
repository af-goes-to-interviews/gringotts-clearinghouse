//package com.gringotts
//
//import cats.effect.IO
//import cats.effect.testing.scalatest.AsyncIOSpec
//import com.gringotts.common.Constants.Transformation.ExceptionMessages
//import com.gringotts.common.exceptions.InvalidContentException
//import com.gringotts.common.{Configuration, Constants}
//import com.gringotts.transform.Transformer
//import org.scalatest.compatible.Assertion
//import org.scalatest.funsuite.AsyncFunSuite
//import org.scalatest.{Assertions, BeforeAndAfterAll}
//import org.typelevel.log4cats.SelfAwareStructuredLogger
//import org.typelevel.log4cats.slf4j.Slf4jLogger
//
//import java.nio.file.Paths
//
//class TransformerTestsSuite extends AsyncFunSuite with AsyncIOSpec with BeforeAndAfterAll:
//  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
//
//  test("Validate - failure - empty content") {
//    val result = Transformer.validated("")
//
//    assertLeftHasExceptionWithMessage(result, ExceptionMessages.not2rows)
//  }
//
//  test("Validate - failure - different number of fields") {
//    val result = Transformer.validated("""
//                                         |a,b,c
//                                         |1
//                                         |""".stripMargin)
//
//    assertLeftHasExceptionWithMessage(result, ExceptionMessages.headerAndContentFields)
//  }
//
//  test("Validate - failure - no credit field") {
//    val result = Transformer.validated("""
//                                         |a,Debit,UDF
//                                         |1,2,3
//                                         |""".stripMargin)
//
//    assertLeftHasExceptionWithMessage(result, ExceptionMessages.noCredit)
//  }
//
//  test("Validate - failure - no debit field") {
//    val result = Transformer.validated("""
//                                         |Credit,b,UDF
//                                         |1,2,3
//                                         |""".stripMargin)
//
//    assertLeftHasExceptionWithMessage(result, ExceptionMessages.noDebit)
//  }
//
//  test("Validate - failure - no UDF field") {
//    val result = Transformer.validated("""
//                                         |Credit,Debit,c
//                                         |1,2,3
//                                         |""".stripMargin)
//
//    assertLeftHasExceptionWithMessage(result, ExceptionMessages.noUdf)
//  }
//
//  test("Validate - failure - invalid credit field") {
//    val result = Transformer.validated("""
//                                         |Credit,Debit,UDF
//                                         |hello,2,3
//                                         |""".stripMargin)
//
//    assertLeftHasExceptionWithMessage(result, ExceptionMessages.invalidCredit)
//  }
//
//  test("Validate - failure - invalid debit field") {
//    val result = Transformer.validated("""
//                                         |Credit,Debit,UDF
//                                         |1,hello,3
//                                         |""".stripMargin)
//
//    assertLeftHasExceptionWithMessage(result, ExceptionMessages.invalidDebit)
//  }
//
//  test("Validate - failure - invalid UDF field") {
//    val result = Transformer.validated("""
//                                         |Credit,Debit,UDF
//                                         |1,2,hello
//                                         |""".stripMargin)
//
//    assertLeftHasExceptionWithMessage(result, ExceptionMessages.invalidUdf)
//  }
//
//  def assertLeftHasExceptionWithMessage(
//      either: Either[InvalidContentException, (Int, BigDecimal)],
//      msg: String,
//  ): Assertion =
//    assert(either.isLeft)
//
//    either match
//      case Left(exc: InvalidContentException) => assert(exc.getMessage == msg)
//      case _                                  => fail("Expected an InvalidContentException")
//
//  test("Validate - success") {
//    val result = Transformer.validated(
//      """
//        |Credit,Debit,UDF
//        |10,20,123
//        |""".stripMargin,
//    )
//
//    assert(result.isRight)
//    assert(result == Right((123, BigDecimal(-10))))
//  }
//
//  test("Aggregate - success") {
//    val dummyPath = Paths.get("/tmp")
//
//    val result = Transformer.aggregated(
//      List(
//        (dummyPath, (1, BigDecimal(5))),
//        (dummyPath, (1, BigDecimal(-5))),
//        (dummyPath, (10, BigDecimal(-5))),
//        (dummyPath, (20, BigDecimal(5))),
//      ),
//    )
//
//    assert(result.size == 2)
//    assert(result.keySet == Set(10, 20))
//    assert(result(10) == -5)
//    assert(result(20) == 5)
//  }
//
//  test("Transform - success - 1 output file") {
//    val input = Map(
//      Paths.get("/tmp") -> Right("""
//                                   |Credit,Debit,UDF
//                                   |10,5,123
//                                   |""".stripMargin),
//    )
//
//    Transformer
//      .transform(input, Configuration("", "", "Add {{amount}}", "Take {{amount}}"))
//      .asserting(result =>
//        assert(result.summaryFile.content.contains("1 vault"))
//        assert(result.outputFiles.size == 1)
//        assert(result.outputFiles.head.content == "Add 5"),
//      )
//  }
//
//  test("Transform - success - no output files") {
//    val input = Map(
//      Paths.get("/tmp") -> Right("""
//                                   |Credit,Debit,UDF
//                                   |10,10,123
//                                   |""".stripMargin),
//    )
//
//    Transformer
//      .transform(input, Configuration("", "", "Add {{amount}}", "Take {{amount}}"))
//      .asserting(result =>
//        assert(result.summaryFile.content.contains("0 vault"))
//        assert(result.outputFiles.isEmpty),
//      )
//  }
