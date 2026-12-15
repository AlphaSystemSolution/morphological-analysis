package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package single

import examples_generator.model.{ ColumnData, RowData, TableData }
import ui.model.{ ExampleRequest, InsertPosition }
import ui.utils.TableBuilder
import javafx.scene.control.{ Control, Skin }
import scalafx.beans.property.{ ObjectProperty, ReadOnlyBooleanWrapper, ReadOnlyObjectProperty, ReadOnlyObjectWrapper }
import scalafx.collections.ObservableBuffer

import java.util.UUID
import scala.compiletime.uninitialized

class SingleTableView extends ActionableControl {

  private[single] val tableDataProperty = new ObjectProperty[TableData](this, "tableData")
  private val selectedRowPropertyWrapper = new ReadOnlyObjectWrapper[RowData](this, "selectedRow")
  private val selectedColumnPropertyWrapper = new ReadOnlyObjectWrapper[ColumnData](this, "selectedColumn")
  private val dirtyPropertyWrapper = new ReadOnlyBooleanWrapper(this, "dirty", false)

  setSkin(createDefaultSkin())

  private var tableBuilder: TableBuilder = uninitialized
  tableDataProperty.onChange((_, _, nv) => if Option(nv).isDefined then tableBuilder = TableBuilder(nv))

  def tableData: TableData = tableDataProperty.get
  def tableData_=(value: TableData): Unit = tableDataProperty.set(value)

  def selectedRowProperty: ReadOnlyObjectProperty[RowData] = selectedRowPropertyWrapper.readOnlyProperty
  def selectedColumnProperty: ReadOnlyObjectProperty[ColumnData] = selectedColumnPropertyWrapper.readOnlyProperty

  private[single] def selectRow(value: RowData): Unit = selectedRowPropertyWrapper.value = value
  private[single] def clearRowSelection(): Unit = selectedRowPropertyWrapper.value = null

  private[single] def selectColumn(value: ColumnData): Unit = selectedColumnPropertyWrapper.value = value
  private[single] def clearColumnSelection(): Unit = selectedColumnPropertyWrapper.value = null

  override def createDefaultSkin(): Skin[?] = skin.SingleTableSkin(this)
}

object SingleTableView {
  def apply(): SingleTableView = new SingleTableView()
}
