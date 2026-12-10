package com.alphasystem
package arabic
package examples_generator

import examples_generator.model.{
  DataFile,
  DataFileKind,
  SingleTableData,
  TableColumnInfo,
  TableData,
  TableProperties,
  fromExampleData,
  readDataFile,
  toDataFileYaml,
  toExampleDataJson
}
import morphologicalchart.{ Conjugations, fromConjugations, toConjugationsJson }
import munit.FunSuite

import java.nio.file.{ Files, Path }
import java.util.UUID

class DataFileSpec extends FunSuite {

  private def withTempFile(content: String)(f: Path => Unit): Unit = {
    val path = Files.createTempFile("data-file", ".yml")
    Files.writeString(path, content)
    try f(path)
    finally Files.deleteIfExists(path)
  }

  private val exampleData = SingleTableData(
    Seq(TableData(UUID.randomUUID(), TableProperties("test", Seq(TableColumnInfo(UUID.randomUUID(), 100)))))
  )

  test("readDataFile: reads legacy example file without fileType") {
    withTempFile(fromExampleData(exampleData)) { path =>
      readDataFile(path) match {
        case DataFile.ExampleFile(data) => assertEquals(data, exampleData)
        case other                      => fail(s"Unexpected: $other")
      }
    }
  }

  test("readDataFile: reads tagged example file") {
    withTempFile(toDataFileYaml(DataFileKind.Example, toExampleDataJson(exampleData))) { path =>
      readDataFile(path) match {
        case DataFile.ExampleFile(data) => assertEquals(data, exampleData)
        case other                      => fail(s"Unexpected: $other")
      }
    }
  }

  test("readDataFile: reads legacy conjugations file without fileType") {
    val conjugations = Conjugations(single = Some(Seq.empty))
    withTempFile(fromConjugations(conjugations)) { path =>
      readDataFile(path) match {
        case DataFile.ConjugationsFile(data) => assertEquals(data, conjugations)
        case other                           => fail(s"Unexpected: $other")
      }
    }
  }

  test("readDataFile: reads tagged conjugations file") {
    val conjugations = Conjugations(single = Some(Seq.empty))
    withTempFile(toDataFileYaml(DataFileKind.Conjugations, toConjugationsJson(conjugations))) { path =>
      readDataFile(path) match {
        case DataFile.ConjugationsFile(data) => assertEquals(data, conjugations)
        case other                           => fail(s"Unexpected: $other")
      }
    }
  }

  test("readDataFile: unknown fileType fails with descriptive error") {
    withTempFile("fileType: \"Bogus\"\nexamples: []\n") { path =>
      val ex = intercept[Exception](readDataFile(path))
      assert(ex.getMessage.contains("fileType") || ex.getMessage.contains("Bogus"), ex.getMessage)
    }
  }
}
