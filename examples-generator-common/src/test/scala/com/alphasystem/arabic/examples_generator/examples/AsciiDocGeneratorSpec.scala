package com.alphasystem
package arabic
package examples_generator
package examples

import examples_generator.model.*
import munit.FunSuite

import java.nio.file.Files
import java.util.UUID

class AsciiDocGeneratorSpec extends FunSuite {

  private val id = UUID.randomUUID()
  private val separatorValue = (separator: String) => if separator == "!" then s""", separator="$separator"""" else ""
  private val testAttributes = "attributes"

  private def tableData(tag: String) = TableData(
    id = id,
    tableProperties = TableProperties(
      tag = tag,
      columns = Seq(
        TableColumnInfo(
          id = id,
          width = 25,
          horizontalAlignment = HorizontalAlignment.Left,
          verticalAlignment = VerticalAlignment.Center
        ),
        TableColumnInfo(
          id = id,
          width = 20,
          horizontalAlignment = HorizontalAlignment.Right,
          verticalAlignment = VerticalAlignment.Top
        ),
        TableColumnInfo(
          id = id,
          width = 55,
          horizontalAlignment = HorizontalAlignment.Center,
          verticalAlignment = VerticalAlignment.Bottom
        )
      ),
      frame = Frame.All,
      grid = Grid.All
    )
  )

  private def expectedTable(tag: String, separator: String) =
    Seq(
      s"// tag::$tag[]",
      s"""[cols="<.^25%,>.<20%,^.>55%", align="center", halign="center", valign="center", frame="all", grid="all"${separatorValue(
          separator
        )}]""",
      s"$separator===",
      "",
      s"$separator===",
      s"// end::$tag[]",
      ""
    )

  private val singleExampleData = ExampleData(examples = Some(Seq(tableData("test"))))

  private val nestedExampleData =
    ExampleData(nested = Some(Seq(NestedTableData("nested", false, Seq(tableData("first"), tableData("second"))))))

  private def expectedNested =
    Seq(
      "// tag::nested[]",
      "[.MultiColumnNestedTable]",
      """[cols="^.^1,^.^1", align="center", halign="center", valign="center"]""",
      "|===",
      "",
      "a|"
    ) ++
      expectedTable("first", "!") ++ expectedTable("second", "!") ++ Seq("|===", "// end::nested[]", "")

  private val tableTestData = Seq(
    (
      "DocumentGenerator: should generate table, default table",
      singleExampleData,
      testAttributes +: expectedTable("test", "|")
    ),
    ("DocumentGenerator: should generate table, nested table", nestedExampleData, testAttributes +: expectedNested)
  )

  tableTestData.foreach { case (name, exampleData, expected) =>
    test(name) {
      assertEquals(ExampleFileGenerator.buildTable(exampleData, testAttributes), expected)
    }
  }

  private val buildRowData = {
    val arabicColumn = ColumnData(id, ColumnType.Arabic, text = "First")
    val translationColumn = ColumnData(id, ColumnType.Translation, text = "Second")
    val otherColumn = ColumnData(id, ColumnType.Other, text = "Third")
    val highlightedColumn = ColumnData(
      id,
      ColumnType.Arabic,
      text = "First second",
      highlights = Seq(HighlightRange(id, TokenHighLight(1), TokenHighLight(1)))
    )

    val multiColumnRow = RowData(id = id, columns = Seq(arabicColumn, translationColumn, otherColumn))
    val emptyRow = RowData(id = id)
    val highlightedRow = RowData(id = id, columns = Seq(highlightedColumn))

    Seq(
      (
        "DocumentGenerator: should build row, default separator",
        "|",
        multiColumnRow,
        Seq("// Row 1", "|[arabicNormal]#First#", "|[translation]#Second#", "|Third", "")
      ),
      (
        "DocumentGenerator: should build row, nested separator",
        "!",
        multiColumnRow,
        Seq("// Row 1", "![arabicNormal]#First#", "![translation]#Second#", "!Third", "")
      ),
      ("DocumentGenerator: should build empty row", "|", emptyRow, Seq("// Row 1", "")),
      (
        "DocumentGenerator: should build row with highlighted column",
        "|",
        highlightedRow,
        Seq("// Row 1", "|[arabicNormal]#{nbsp}##First## second#", "")
      )
    )
  }

  buildRowData.foreach { case (name, separator, row, expected) =>
    test(name) {
      HighLighter.disableEncoding()
      val obtained = ExampleFileGenerator.buildRow(separator)(row, 0)
      assertEquals(obtained, expected)
    }
  }

  private val generateDocumentData = Seq(
    (
      "DocumentGenerator: should generate document, default table",
      singleExampleData,
      (a: String) => a +: expectedTable("test", "|")
    ),
    ("DocumentGenerator: should generate document, nested table", nestedExampleData, (a: String) => a +: expectedNested)
  )

  generateDocumentData.foreach { case (name, exampleData, expected) =>
    test(name) {
      val destPath = Files.createTempFile("generate-document", ".adoc")
      try {
        val obtainedPath = ExampleFileGenerator.generateDocument(exampleData, destPath)
        assertEquals(obtainedPath, destPath)
        val obtained = Files.readString(destPath)
        val attributes = asciidoc.loadAttributes(destPath.getParent)
        assertEquals(obtained, expected(attributes).mkString("", System.lineSeparator(), System.lineSeparator()))
      } finally {
        Files.deleteIfExists(destPath)
        Files.deleteIfExists(destPath.resolveSibling(".attributes.txt"))
      }
    }
  }
}
