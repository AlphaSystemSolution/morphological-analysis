package com.alphasystem
package arabic
package examples_generator
package examples

import examples_generator.model.{ ExampleData, NestedTableData, RowData, SingleTableData, TableData }

import java.nio.file.{ Files, Path }
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

object ExampleFileGenerator {

  private[examples] def buildTable(exampleData: ExampleData, attributes: String): Seq[String] = {
    val buffer = ListBuffer[String](attributes)
    exampleData.examples.map(buildSingleTables(_, false)).foreach(buffer.addAll)
    exampleData.nested.getOrElse(Seq.empty).map(buildNestedTable).foreach(buffer.addAll)
    buffer.toSeq
  }

  private def buildSingleTables(tableRequests: Seq[TableData], nestedTable: Boolean) = {
    val buffer = ListBuffer[String]()
    tableRequests.foreach { tableData =>
      val separator = if nestedTable then "!" else "|"
      val tableProperties = tableData.tableProperties
      val tag = tableProperties.tag
      if tag.nonEmpty then buffer.addOne(s"// tag::$tag[]")
      tableProperties.role.foreach(role => buffer.addOne(s"[.$role]"))
      buffer.addOne(tableData.tableDeceleration(separator)).addOne(s"$separator===").addOne("")
      tableData
        .row
        .zipWithIndex
        .map { case (row, index) =>
          buildRow(separator)(row, index)
        }
        .foreach(buffer.addAll)
      buffer.addOne(s"$separator===")
      if tag.nonEmpty then buffer.addOne(s"// end::$tag[]")
      buffer.addOne("")
    }
    buffer.toSeq
  }

  private def buildNestedTable(nestedTableData: NestedTableData) = {
    val tag = nestedTableData.tag
    val buffer = ListBuffer[String]()
    buffer.addOne(s"// tag::$tag[]")
    if nestedTableData.unbreakable then buffer.addOne("[%unbreakable]")
    buffer.addOne("[.MultiColumnNestedTable]")
    buffer
      .addOne(s"""[cols="${nestedTableData.columnDeclaration}", align="center", halign="center", valign="center"]""")
      .addOne("|===")
      .addOne("")

    val tables = nestedTableData.tables
    if tables.nonEmpty then buffer.addOne("a|").addAll(buildSingleTables(tables, true))

    buffer.addOne("|===").addOne(s"// end::$tag[]").addOne("")
    buffer.toSeq
  }

  private[examples] def buildTable(
    singleTableData: SingleTableData,
    nestedTable: Boolean = false,
    attributes: String
  ): Seq[String] = buildSingleTables(singleTableData.examples, nestedTable)

  private[examples] def buildRow(separator: String)(rowData: RowData, index: Int): Seq[String] =
    s"// Row ${index + 1}" +: rowData.columns.map(ColumnGenerator.buildColumn(separator)) :+ ""

  def generateDocument(exampleData: ExampleData, destPath: Path): Path = {
    val attributes = asciidoc.loadAttributes(destPath.getParent)
    Files.write(destPath, buildTable(exampleData, attributes).asJava)
  }
}
