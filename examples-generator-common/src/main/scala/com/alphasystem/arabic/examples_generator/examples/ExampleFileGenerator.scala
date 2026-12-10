package com.alphasystem
package arabic
package examples_generator
package examples

import examples_generator.model.{ SingleTableData, RowData }

import java.nio.file.{ Files, Path }
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

object ExampleFileGenerator {

  private[examples] def buildTable(
                                    singleTableData: SingleTableData,
                                    nestedTable: Boolean = false,
                                    attributes: String
  ): Seq[String] = {
    val tableRequests = singleTableData.examples
    val buffer = ListBuffer[String]()
    if attributes.nonEmpty then buffer.addOne(attributes)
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

  private[examples] def buildRow(separator: String)(rowData: RowData, index: Int): Seq[String] =
    s"// Row ${index + 1}" +: rowData.columns.map(ColumnGenerator.buildColumn(separator)) :+ ""

  def generateDocument(
                        singleTableData: SingleTableData,
                        destPath: Path,
                        nestedTable: Boolean = false
  ): Path = {
    val attributes = asciidoc.loadAttributes(destPath.getParent)
    Files.write(destPath, buildTable(singleTableData, nestedTable, attributes).asJava)
  }
}
