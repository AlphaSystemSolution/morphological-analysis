package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package nested

import examples_generator.model.{ ColumnData, NestedTableData, RowData, TableData, TableProperties }
import ui.model.{ Action, InsertPosition }
import ui.utils.TableBuilder
import javafx.scene.control.Skin
import scalafx.beans.property.{ ObjectProperty, ReadOnlyObjectProperty, ReadOnlyObjectWrapper }
import scalafx.collections.ObservableBuffer

import java.util.UUID

class NestedTableView extends ActionableControl with TableContentView {

  private[nested] val nestedTableProperty = ObjectProperty[NestedTableData](this, "nestedTable")
  private[nested] val selectedInnerTableProperty = ObjectProperty[TableData](this, "selectedInnerTable")
  private val selectedRowPropertyWrapper = new ReadOnlyObjectWrapper[RowData](this, "selectedRow")
  private val selectedColumnPropertyWrapper = new ReadOnlyObjectWrapper[ColumnData](this, "selectedColumn")
  private val tableBuildersProperty = ObservableBuffer[TableBuilder]()

  private[file] var onNestedTableUpdated: NestedTableData => Unit = _ => ()
  private[file] var existingTags: () => Seq[String] = () => Seq.empty
  private[file] var onRemoveNestedTable: UUID => Unit = _ => ()

  nestedTableProperty.onChange((_, _, nv) =>
    if Option(nv).isDefined then tableBuildersProperty.setAll(nv.tables.map(TableBuilder(_))*)
    else tableBuildersProperty.clear()
  )

  actionProperty.onChange((_, _, nv) =>
    nv match {
      case Action.NoAction                     => // do nothing
      case Action.AddRow(position)             => handleAddRow(position)
      case Action.RemoveRow(rowId)             => handleRemoveRow(rowId)
      case Action.UpdateColumn(columnData)     => handleUpdateColumn(columnData)
      case Action.UpdateTable(tableProperties) => handleUpdateTable(tableProperties)
      case Action.RemoveTable(tableId)         =>
        // only the nested root may be removed; inner-table deletion is not allowed
        if Option(nestedTable).exists(_.id == tableId) then onRemoveNestedTable(tableId)
        action = Action.NoAction
      case Action.UpdateNestedTable(tag, unbreakable) => handleUpdateNestedTable(tag, unbreakable)
      case Action.SelectColumn(_) | Action.SelectTable(_) | Action.SelectNestedTable(_) =>
      // these will be handled by NestedTableSkin
      case _ => // do nothing
    }
  )

  private def handleUpdateNestedTable(tag: String, unbreakable: Boolean): Unit = {
    Option(nestedTable).foreach { current =>
      val duplicate = tag != current.tag && existingTags().contains(tag)
      if !duplicate then applyNestedUpdate(current.copy(tag = tag, unbreakable = unbreakable))
    }
    action = Action.NoAction
  }

  override def selectedRowProperty: ReadOnlyObjectProperty[RowData] = selectedRowPropertyWrapper.readOnlyProperty
  override def selectedColumnProperty: ReadOnlyObjectProperty[ColumnData] =
    selectedColumnPropertyWrapper.readOnlyProperty
  override def columnsEditable: Boolean = false

  def nestedTable: NestedTableData = nestedTableProperty.value
  def nestedTable_=(value: NestedTableData): Unit = nestedTableProperty.value = value

  private[file] def selectInnerTable(value: TableData): Unit = selectedInnerTableProperty.value = value
  private[file] def selectRow(value: RowData): Unit = selectedRowPropertyWrapper.value = value
  private[file] def clearRowSelection(): Unit = selectedRowPropertyWrapper.value = null
  private[file] def selectColumn(value: ColumnData): Unit = selectedColumnPropertyWrapper.value = value
  private[file] def clearColumnSelection(): Unit = selectedColumnPropertyWrapper.value = null

  private def rowIndexOf(rowId: UUID): Option[Int] =
    Option(nestedTable)
      .toSeq
      .flatMap(_.tables)
      .flatMap { table =>
        val index = table.row.indexWhere(_.id == rowId)
        if index >= 0 then Some(index) else None
      }
      .headOption

  private def applyNestedUpdate(updated: NestedTableData): Unit = {
    nestedTable = updated
    onNestedTableUpdated(updated)
  }

  private def handleAddRow(position: InsertPosition): Unit = {
    Option(nestedTable).foreach { currentNested =>
      val rowIndex = Option(selectedRowPropertyWrapper.value).flatMap(row => rowIndexOf(row.id))
      val updatedTables = currentNested
        .tables
        .zip(tableBuildersProperty.toSeq)
        .map { (table, builder) =>
          val anchorRowId = rowIndex.flatMap(index => table.row.lift(index).map(_.id))
          val newRow = builder.addRow(anchorRowId, position)
          (builder.tableData, newRow)
        }
      if updatedTables.nonEmpty then {
        applyNestedUpdate(currentNested.copy(tables = updatedTables.map(_._1)))
        updatedTables.headOption.map(_._2).foreach(selectRow)
        clearColumnSelection()
      }
    }
    action = Action.NoAction
  }

  private def handleRemoveRow(rowId: UUID): Unit = {
    Option(nestedTable).foreach { currentNested =>
      rowIndexOf(rowId).foreach { rowIndex =>
        val updatedTables = currentNested
          .tables
          .zip(tableBuildersProperty.toSeq)
          .map { (table, builder) =>
            table.row.lift(rowIndex).foreach(row => builder.removeRow(row.id))
            builder.tableData
          }
        applyNestedUpdate(currentNested.copy(tables = updatedTables))
        clearRowSelection()
        clearColumnSelection()
      }
    }
    action = Action.NoAction
  }

  private def handleUpdateColumn(columnData: ColumnData): Unit = {
    Option(nestedTable).foreach { currentNested =>
      val tableIndex =
        currentNested.tables.indexWhere(_.row.exists(_.columns.exists(_.id == columnData.id)))
      if tableIndex >= 0 then {
        val builders = tableBuildersProperty.toSeq
        builders(tableIndex).addOrUpdateColumn(None, Some(columnData.id), columnData)
        val updatedTables =
          builders.zipWithIndex.map { (builder, index) =>
            if index == tableIndex then builder.tableData else currentNested.tables(index)
          }
        applyNestedUpdate(currentNested.copy(tables = updatedTables))
        updatedTables(tableIndex).row.find(_.columns.exists(_.id == columnData.id)).foreach { row =>
          selectRow(row)
          selectColumn(columnData)
        }
      }
    }
    action = Action.NoAction
  }

  private def handleUpdateTable(tableProperties: TableProperties): Unit = {
    Option(nestedTable).foreach { currentNested =>
      val selectedId = Option(selectedInnerTableProperty.value).map(_.id)
      val tableIndex = selectedId match {
        case Some(id) => currentNested.tables.indexWhere(_.id == id)
        case None     => -1
      }
      if tableIndex >= 0 then {
        val builders = tableBuildersProperty.toSeq
        val builder = builders(tableIndex)
        val currentTable = currentNested.tables(tableIndex)
        val oldColumnIds = currentTable.tableProperties.columns.map(_.id).toSet
        tableProperties
          .columns
          .zipWithIndex
          .filterNot((column, _) => oldColumnIds(column.id))
          .sortBy(_._2)
          .foreach((info, index) => builder.addColumn(info, index))
        builder.updateTableProperties(tableProperties)
        val updatedTables = currentNested.tables.updated(tableIndex, builder.tableData)
        applyNestedUpdate(currentNested.copy(tables = updatedTables))
        selectInnerTable(builder.tableData)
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
