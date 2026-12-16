package com.alphasystem
package arabic
package examples_generator
package model

import java.util.UUID
import scala.collection.mutable.ListBuffer

case class TableData(id: UUID, tableProperties: TableProperties, row: Seq[RowData] = Seq.empty) {
  lazy val tag: String = tableProperties.tag

  def tableDeceleration(separator: String): String = {
    val buffer = new ListBuffer[String]()

    val cols = tableProperties.columnString
    buffer.addOne(s"""cols="$cols"""")

    buffer.addOne(s"""align="center"""")
    buffer.addOne(s"""halign="center"""")
    buffer.addOne(s"""valign="center"""")

    val tableWidth = tableProperties.tableWidth
    if tableWidth < 100 then buffer.addOne(s"""width="$tableWidth%"""")

    buffer.addOne(s"""frame="${tableProperties.frame.name().toLowerCase}"""")
    buffer.addOne(s"""grid="${tableProperties.grid.name().toLowerCase}"""")
    if separator == "!" then buffer.addOne(s"""separator="$separator"""")

    buffer.mkString("[", ", ", "]")
  }
}

case class RowData(id: UUID, columns: Seq[ColumnData] = Seq.empty)

object RowData {
  def apply(): RowData =
    new RowData(UUID.randomUUID(), Seq(ColumnData(UUID.randomUUID(), ColumnType.Other, "{nbsp}")))
}

case class NestedTableData(id: UUID, tag: String, unbreakable: Boolean, tables: Seq[TableData]) {
  require(tag.nonEmpty, "Tag cannot be empty string")
  require(tables.nonEmpty && tables.length > 1, "Tables cannot be empty")

  lazy val columnDeclaration: String = tables.indices.map(_ => "^.^1").mkString(",")
}

object NestedTableData {
  def apply(tableProperties: TableProperties): NestedTableData = {
    val numOfInnerTables = tableProperties.numOfInnerTables.getOrElse(0)
    val tables =
      (1 to numOfInnerTables).map(index =>
        TableData(
          id = UUID.randomUUID(),
          tableProperties = TableProperties(
            tag = s"table-$index",
            columns = tableProperties.columns
          )
        )
      )
    NestedTableData(UUID.randomUUID(), tableProperties.tag, tableProperties.unbreakable.getOrElse(false), tables)
  }
}

case class ExampleData(examples: Option[Seq[TableData]] = None, nested: Option[Seq[NestedTableData]] = None)
