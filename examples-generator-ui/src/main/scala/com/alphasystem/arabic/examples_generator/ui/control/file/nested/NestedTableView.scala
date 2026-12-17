package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package nested

import com.alphasystem.arabic.examples_generator.model.{ ColumnData, NestedTableData, RowData }
import com.alphasystem.arabic.examples_generator.ui.model.{ Action, InsertPosition }
import com.alphasystem.arabic.examples_generator.ui.utils.TableBuilder
import javafx.scene.control.Skin
import scalafx.beans.property.{ ObjectProperty, ReadOnlyObjectProperty, ReadOnlyObjectWrapper }
import scalafx.collections.ObservableBuffer

class NestedTableView extends ActionableControl with TableContentView {

  private[nested] val nestedTableProperty = ObjectProperty[NestedTableData](this, "nestedTable")
  private val selectedRowPropertyWrapper = new ReadOnlyObjectWrapper[RowData](this, "selectedRow")
  private val selectedColumnPropertyWrapper = new ReadOnlyObjectWrapper[ColumnData](this, "selectedColumn")
  private val tableBuildersProperty = ObservableBuffer[TableBuilder]()

  private[file] var onNestedTableUpdated: NestedTableData => Unit = _ => ()

  nestedTableProperty.onChange((_, _, nv) =>
    if Option(nv).isDefined then tableBuildersProperty.setAll(nv.tables.map(TableBuilder(_))*)
    else tableBuildersProperty.clear()
  )

  actionProperty.onChange((_, _, nv) =>
    nv match {
      case Action.NoAction         => // do nothing
      case Action.AddRow(position) => handleAddRow(position)
      case _                       => // do nothing
    }
  )

  override def selectedRowProperty: ReadOnlyObjectProperty[RowData] = selectedRowPropertyWrapper.readOnlyProperty
  override def selectedColumnProperty: ReadOnlyObjectProperty[ColumnData] =
    selectedColumnPropertyWrapper.readOnlyProperty

  def nestedTable: NestedTableData = nestedTableProperty.value
  def nestedTable_=(value: NestedTableData): Unit = nestedTableProperty.value = value

  private def handleAddRow(position: InsertPosition): Unit = {
    Option(nestedTable).foreach { currentNested =>
      val updatedTables = tableBuildersProperty.toSeq.map { builder =>
        builder.addRow(None, position)
        builder.tableData
      }
      if updatedTables.nonEmpty then {
        val updated = currentNested.copy(tables = updatedTables)
        nestedTable = updated
        onNestedTableUpdated(updated)
      }
    }
    action = Action.NoAction
  }

  setSkin(createDefaultSkin())

  override def createDefaultSkin(): Skin[?] = skin.NestedTableSkin(this)
}

object NestedTableView {
  def apply(): NestedTableView = new NestedTableView()
}
