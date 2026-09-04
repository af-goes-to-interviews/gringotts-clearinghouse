//package com.gringotts
//
//import cats.effect.IO
//import cats.effect.testing.scalatest.AsyncIOSpec
//import com.gringotts.common.{ Configuration, SimpleFileAbstraction }
//import com.gringotts.load.Loader
//import com.gringotts.transform.TransformResult
//import org.scalatest.BeforeAndAfterAll
//import org.scalatest.funsuite.AsyncFunSuite
//import org.typelevel.log4cats.SelfAwareStructuredLogger
//import org.typelevel.log4cats.slf4j.Slf4jLogger
//
//import java.nio.file.{ Files, Path }
//import scala.compiletime.uninitialized
//
//class LoaderTestsSuite extends AsyncFunSuite with AsyncIOSpec with BeforeAndAfterAll:
//  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
//
//  var outputDir: Path = uninitialized
//
//  override def beforeAll(): Unit =
//    outputDir = Files.createTempDirectory("gringotts-clearinghouse_test-output")
//
//  override def afterAll(): Unit =
//    Files
//      .walk(outputDir)
//      .sorted(java.util.Comparator.reverseOrder())
//      .forEach(Files.delete(_))
//
//  test("Load - success") {
//    val config = Configuration("", outputDir.toString, "", "")
//    val summary = SimpleFileAbstraction("summary.out", "hello")
//    val workOrders = List(SimpleFileAbstraction("1.out", "howdy"), SimpleFileAbstraction("2.out", "aloha"))
//    val transformResults = TransformResult(summary, workOrders)
//
//    for
//      _ <- Loader.load(transformResults, config)
//      summaryContent <- IO(Files.readString(outputDir.resolve(summary.title)))
//      order1Content <- IO(Files.readString(outputDir.resolve(workOrders(0).title)))
//      order2Content <- IO(Files.readString(outputDir.resolve(workOrders(1).title)))
//    yield
//      assertResult("hello")(summaryContent)
//      assertResult("howdy")(order1Content)
//      assertResult("aloha")(order2Content)
//  }
