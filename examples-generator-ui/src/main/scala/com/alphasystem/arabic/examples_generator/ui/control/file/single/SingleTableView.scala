package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package single

import examples_generator.model.{ ColumnData, RowData, TableData, TableProperties }
import ui.model.{ Action, ExampleRequest, InsertPosition }
import ui.utils.TableBuilder
import javafx.scene.control.{ Control, Skin }
import scalafx.beans.property.{ ObjectProperty, ReadOnlyObjectProperty, ReadOnlyObjectWrapper }
import scalafx.collections.ObservableBuffer

import java.util.UUID
import scala.compiletime.uninitialized

class SingleTableView extends ActionableControl with TableContentView {

  private[single] val tableDataProperty: ObjectProperty[TableData] = new ObjectProperty[TableData](this, "tableData")
  private val selectedRowPropertyWrapper = new ReadOnlyObjectWrapper[RowData](this, "selectedRow")
  private val selectedColumnPropertyWrapper = new ReadOnlyObjectWrapper[ColumnData](this, "selectedColumn")

  private[file] var onTableUpdated: TableData => Unit = _ => ()
  private[file] var existingTags: () => Seq[String] = () => Seq.empty
  private[file] var onRemoveTable: UUID => Unit = _ => ()

  setSkin(createDefaultSkin())

  private var tableBuilder: TableBuilder = uninitialized
  tableDataProperty.onChange((_, _, nv) => if Option(nv).isDefined then tableBuilder = TableBuilder(nv))
  actionProperty.onChange((_, _, nv) => {
    nv match {
      case Action.NoAction                              => // do nothing
      case Action.AddRow(insertPosition)                => handleAddRow(insertPosition)
      case Action.AddColumn(columnData, insertPosition) => handleInsertColumn(columnData, insertPosition)
      case Action.UpdateColumn(columnData)              => handleUpdateColumn(columnData)
      case Action.UpdateTable(tableProperties)          => handleUpdateTable(tableProperties)
      case Action.RemoveRow(rowId)                      => handleRemoveRow(rowId)
      case Action.RemoveColumn(columnId)                => handleRemoveColumn(columnId)
      case Action.RemoveTable(tableId)                  =>
        onRemoveTable(tableId)
        action = Action.NoAction
      case Action.SelectColumn(_) | Action.SelectTable(_) => // these will be handled by SingleTableSkin
      case _                                              => // do nothing
    }
  })

  def tableData: TableData = tableDataProperty.get
  def tableData_=(value: TableData): Unit = tableDataProperty.set(value)

  def selectedRowProperty: ReadOnlyObjectProperty[RowData] = selectedRowPropertyWrapper.readOnlyProperty
  def selectedColumnProperty: ReadOnlyObjectProperty[ColumnData] = selectedColumnPropertyWrapper.readOnlyProperty
  override def columnsEditable: Boolean = true

  private[file] def selectRow(value: RowData): Unit = selectedRowPropertyWrapper.value = value
  private[file] def clearRowSelection(): Unit = selectedRowPropertyWrapper.value = null

  private[file] def selectColumn(value: ColumnData): Unit = selectedColumnPropertyWrapper.value = value
  private[file] def clearColumnSelection(): Unit = selectedColumnPropertyWrapper.value = null

  private def handleAddRow(position: InsertPosition): Unit = {
    Option(tableBuilder).foreach { builder =>
      val newRow = builder.addRow(Option(selectedRowPropertyWrapper.value).map(_.id), position)
      selectedRowPropertyWrapper.value = newRow
      clearColumnSelection()
      applyTableUpdate()
    }
    action = Action.NoAction
  }

  private def handleInsertColumn(columnData: ColumnData, position: InsertPosition): Unit = {
    Option(tableBuilder).foreach { builder =>
      val rowId = Option(selectedRowPropertyWrapper.value).map(_.id)
      val referenceColumnId = Option(selectedColumnPropertyWrapper.value).map(_.id)
      builder.addOrUpdateColumn(rowId, referenceColumnId, columnData, Some(position))
      rowId.flatMap(id => builder.tableData.row.find(_.id == id)).foreach(selectedRowPropertyWrapper.value = _)
      selectedColumnPropertyWrapper.value = columnData
      applyTableUpdate()
    }
    action = Action.NoAction
  }

  private def handleUpdateColumn(columnData: ColumnData): Unit = {
    Option(tableBuilder).foreach { builder =>
      builder.addOrUpdateColumn(None, Some(columnData.id), columnData)
      builder.tableData.row.find(_.columns.exists(_.id == columnData.id)).foreach { updatedRow =>
        selectedRowPropertyWrapper.value = updatedRow
        selectedColumnPropertyWrapper.value = columnData
      }
      applyTableUpdate()
    }
    action = Action.NoAction
  }

  private def handleUpdateTable(tableProperties: TableProperties): Unit = {
    Option(tableData)
      .filter(_ =>
        !existingTags().contains(tableProperties.tag) || tableData.tableProperties.tag == tableProperties.tag
      )
      .foreach { currentTable =>
        Option(tableBuilder) match {
          case Some(builder) =>
            val oldColumnIds = currentTable.tableProperties.columns.map(_.id).toSet
            // insert each added column at its final grid index in ascending order;
            // earlier inserts don't disturb later final indices
            tableProperties
              .columns
              .zipWithIndex
              .filterNot((column, _) => oldColumnIds(column.id))
              .sortBy(_._2)
              .foreach((info, index) => builder.addColumn(info, index))
            builder.updateTableProperties(tableProperties)
            applyTableUpdate()
          case None =>
            val updatedTable = currentTable.copy(tableProperties = tableProperties)
            tableBuilder = new TableBuilder(updatedTable)
            tableData = updatedTable
            onTableUpdated(updatedTable)
        }
      }
    action = Action.NoAction
  }

  private def handleRemoveRow(rowId: UUID): Unit = {
    Option(tableBuilder).foreach { builder =>
      builder.removeRow(rowId)
      clearRowSelection()
      clearColumnSelection()
      applyTableUpdate()
    }
    action = Action.NoAction
  }

  private def handleRemoveColumn(columnId: UUID): Unit = {
    Option(tableBuilder).foreach { builder =>
      builder.removeColumn(None, columnId)
      Option(selectedRowPropertyWrapper.value)
        .flatMap(row => builder.tableData.row.find(_.id == row.id))
        .foreach(selectedRowPropertyWrapper.value = _)
      clearColumnSelection()
      applyTableUpdate()
    }
    action = Action.NoAction
  }

  private def applyTableUpdate(): Unit =
    Option(tableBuilder).foreach { builder =>
      val updatedTable = builder.tableData
      tableData = updatedTable
      onTableUpdated(updatedTable)
    }

  override def createDefaultSkin(): Skin[?] = skin.SingleTableSkin(this)
}

object SingleTableView {
  def apply(): SingleTableView = new SingleTableView()
}
