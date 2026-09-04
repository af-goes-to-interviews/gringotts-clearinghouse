package com.gringotts

import cats.effect.IO
import com.gringotts.common.Configuration
import com.gringotts.transform.Transformer
import munit.CatsEffectSuite
import org.typelevel.log4cats.SelfAwareStructuredLogger
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.nio.file.Paths

class TransformerTestsSuite extends CatsEffectSuite:
  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]

  test("Aggregate - success") {
    val dummyPath = Paths.get("/tmp")

    val result = Transformer.aggregated(
      List(
        (dummyPath, (1, BigDecimal(5))),
        (dummyPath, (1, BigDecimal(-5))),
        (dummyPath, (10, BigDecimal(-5))),
        (dummyPath, (20, BigDecimal(5))),
      ),
    )

    assert(result.size == 2)
    assert(result.keySet == Set(10, 20))
    assert(result(10) == -5)
    assert(result(20) == 5)
  }

  test("Transform - success - 1 output file"):
    val input = Map(
      Paths.get("/tmp") -> Right("""
                                   |Credit,Debit,UDF
                                   |10,5,123
                                   |""".stripMargin),
    )
    Transformer
      .transform(input, Configuration("", "", "Add {{amount}}", "Take {{amount}}"))
      .attempt
      .map {
        case Left(error)   => fail("Unexpected failure", error)
        case Right(result) =>
          assert(result.outputFiles.size == 1)
          assert(result.outputFiles.head.content == "Add 5")
          assert(result.summaryFile.content.contains("1 vault"))
      }

  test("Transform - success - no output files"):
    val input = Map(
      Paths.get("/tmp") -> Right("""
                                   |Credit,Debit,UDF
                                   |10,10,123
                                   |""".stripMargin),
    )

    Transformer
      .transform(input, Configuration("", "", "Add {{amount}}", "Take {{amount}}"))
      .attempt
      .map {
        case Left(error)   => fail("Unexpected failure", error)
        case Right(result) =>
          assert(result.summaryFile.content.contains("0 vault"))
          assert(result.outputFiles.isEmpty)
      }
