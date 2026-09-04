//package com.gringotts
//
//import cats.effect.IO
//import cats.effect.testing.scalatest.AsyncIOSpec
//import com.gringotts.extract.Extractor
//import org.scalatest.BeforeAndAfterAll
//import org.scalatest.funsuite.AsyncFunSuite
//import org.typelevel.log4cats.SelfAwareStructuredLogger
//import org.typelevel.log4cats.slf4j.Slf4jLogger
//
//import java.nio.file.{ Files, Path }
//import scala.collection.mutable.ArrayBuffer
//
//class ExtractorTestsSuite extends AsyncFunSuite with AsyncIOSpec with BeforeAndAfterAll {
//  given logger: SelfAwareStructuredLogger[IO] = Slf4jLogger.getLogger[IO]
//  private val temporaryFiles: ArrayBuffer[Path] = ArrayBuffer[Path]()
//
//  test("Extract - success") {
//    val inputDirPath = Files.createTempDirectory("gringotts_clearinghouse_input")
//    val validFilePath = Files.createTempFile(inputDirPath, "valid_file", ".in")
//    Files.write(validFilePath, "Hello!".getBytes)
//
//    temporaryFiles += validFilePath
//    temporaryFiles += Files.createTempFile(inputDirPath, "invalid_file", ".mystery")
//    temporaryFiles += inputDirPath
//
//    Extractor
//      .extract(inputDirPath.toString)
//      .asserting(result =>
//        assert(result.size == 1)
//        assert(result.keysIterator.next().toString.contains("valid_file"))
//        assert(result.valuesIterator.next().contains("Hello!")),
//      )
//  }
//
//  override def afterAll(): Unit =
//    temporaryFiles.foreach(path => Files.deleteIfExists(path))
//
//    super.afterAll()
//}
