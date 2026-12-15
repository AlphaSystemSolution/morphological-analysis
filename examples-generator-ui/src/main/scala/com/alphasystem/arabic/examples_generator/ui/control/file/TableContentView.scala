package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

import examples_generator.model.{ ColumnData, RowData, TableData }
import scalafx.beans.property.ReadOnlyObjectProperty

/** Contract for views that display and edit a table (single or nested). The parent
  * [[ExampleFileGeneratorView]] delegates its selection state to whichever view is
  * currently active, and the view reports table mutations back via [[onTableUpdated]].
  */
trait TableContentView extends ActionableControl {

  def selectedRowProperty: ReadOnlyObjectProperty[RowData]
  def selectedColumnProperty: ReadOnlyObjectProperty[ColumnData]
  def tableDataProperty: ReadOnlyObjectProperty[TableData]

  private[file] var onTableUpdated: TableData => Unit
}
