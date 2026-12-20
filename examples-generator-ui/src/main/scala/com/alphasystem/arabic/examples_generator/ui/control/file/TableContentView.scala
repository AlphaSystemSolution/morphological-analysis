package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

import examples_generator.model.{ ColumnData, RowData }
import scalafx.beans.property.ReadOnlyObjectProperty

/** Contract for views that display and edit table content (single or nested). The parent [[ExampleFileGeneratorView]]
  * delegates its row/column selection state to whichever view is currently active, and forwards actions to it. Each
  * concrete view exposes its own write-back hook for mutations since the payload type differs per view.
  */
trait TableContentView extends ActionableControl {

  def selectedRowProperty: ReadOnlyObjectProperty[RowData]
  def selectedColumnProperty: ReadOnlyObjectProperty[ColumnData]

  /** Whether columns may be structurally added/removed in this view. Nested tables have a fixed column layout, so
    * column add/remove actions are disabled there.
    */
  def columnsEditable: Boolean
}
