package com.alphasystem
package arabic
package examples_generator
package examples

import com.alphasystem.arabic.examples_generator.model.{ SingleTableData, NestedTableData }

import scala.collection.mutable.ListBuffer

object NestedTableGenerator {

  def buildTable(nestedTableData: NestedTableData, attributes: String): Seq[String] = {
    val tag = nestedTableData.tag
    val tables = nestedTableData.tables
    val buffer = ListBuffer(attributes)
    buffer.addOne(s"// tag::$tag[]")
    if nestedTableData.unbreakable then buffer.addOne("[%unbreakable]")
    buffer.addOne("[.MultiColumnNestedTable]")
    buffer
      .addOne(s"""[cols="${nestedTableData.columnDeclaration}", align="center", halign="center", valign="center"]""")
      .addOne("|===")
      .addOne("")

    tables.map(SingleTableData(_)).map(ExampleFileGenerator.buildTable(_, true, "")).foreach { innerColumn =>
      buffer.addOne("a|").addAll(innerColumn)
    }

    buffer.addOne("|===").addOne(s"// end::$tag[]").addOne("")
    buffer.toSeq
  }
}
