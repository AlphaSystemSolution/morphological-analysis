package com.alphasystem
package arabic
package examples_generator
package model

import java.util.UUID

case class TableProperties(
  tag: String,
  columns: Seq[TableColumnInfo],
  tableWidth: Int = 100,
  frame: Frame = Frame.All,
  grid: Grid = Grid.All,
  role: Option[String] = None,
  numOfInnerTables: Option[Int] = None,
  unbreakable: Option[Boolean] = None) {
  require(tag.nonEmpty, "Tag cannot be empty string")
  require(columns.nonEmpty, "Columns cannot be empty")

  lazy val columnString: String = {
    val totalWidth = columns.map(_.width).sum
    val percentage = if totalWidth == 100 then "%" else ""
    columns.map(_.stringValue).map(_ + percentage).mkString(",")
  }
}

case class TableColumnInfo(
  id: UUID,
  width: Int,
  horizontalAlignment: HorizontalAlignment = HorizontalAlignment.Center,
  verticalAlignment: VerticalAlignment = VerticalAlignment.Center) {
  def stringValue: String = s"${horizontalAlignment.value}${verticalAlignment.value}$width"
}

enum Frame extends Enum[Frame] {
  case None, All, Ends, Sides
}

enum Grid extends Enum[Grid] {
  case None, All, Rows, Cols
}
