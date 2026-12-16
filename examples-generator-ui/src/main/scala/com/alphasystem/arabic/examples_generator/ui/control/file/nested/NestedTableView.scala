package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package nested

import com.alphasystem.arabic.examples_generator.model.{ ColumnData, NestedTableData, RowData }
import com.alphasystem.arabic.examples_generator.ui.utils.TableBuilder
import javafx.scene.control.Skin
import scalafx.beans.property.{ ObjectProperty, ReadOnlyObjectProperty, ReadOnlyObjectWrapper }
import scalafx.collections.ObservableBuffer

class NestedTableView extends ActionableControl with TableContentView {

  private[nested] val nestedTableProperty = ObjectProperty[NestedTableData](this, "nestedTable")
  private val selectedRowPropertyWrapper = new ReadOnlyObjectWrapper[RowData](this, "selectedRow")
  private val selectedColumnPropertyWrapper = new ReadOnlyObjectWrapper[ColumnData](this, "selectedColumn")
  private val tableBuildersProperty = ObservableBuffer[TableBuilder]()

  nestedTableProperty.onChange((_, _, nv) =>
    if Option(nv).isDefined then tableBuildersProperty.setAll(nv.tables.map(TableBuilder(_))*)
    else tableBuildersProperty.clear()
  )

  override def selectedRowProperty: ReadOnlyObjectProperty[RowData] = selectedRowPropertyWrapper.readOnlyProperty
  override def selectedColumnProperty: ReadOnlyObjectProperty[ColumnData] =
    selectedColumnPropertyWrapper.readOnlyProperty

  def nestedTable: NestedTableData = nestedTableProperty.value
  def nestedTable_=(value: NestedTableData): Unit = nestedTableProperty.value = value

  setSkin(createDefaultSkin())

  override def createDefaultSkin(): Skin[?] = skin.NestedTableSkin(this)
}

object NestedTableView {
  def apply(): NestedTableView = new NestedTableView()
}
