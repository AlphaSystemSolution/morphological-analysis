package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

import examples_generator.model.{ ColumnData, ExampleData, NestedTableData, RowData, TableData }
import ui.model.{ Action, ExampleRequest, Tag, TagType }
import javafx.scene.control.Skin
import scalafx.beans.property.{
  ObjectProperty,
  ReadOnlyBooleanProperty,
  ReadOnlyBooleanWrapper,
  ReadOnlyObjectProperty,
  ReadOnlyObjectWrapper
}
import scalafx.collections.ObservableBuffer

import java.nio.file.Path
import java.util.UUID

class ExampleFileGeneratorView extends ActionableControl {

  val exampleRequestProperty: ObjectProperty[Option[ExampleRequest]] =
    new ObjectProperty[Option[ExampleRequest]](this, " exampleRequest")
  private val selectedTablePropertyWrapper = new ReadOnlyObjectWrapper[TableData](this, "selectedTable")
  private val selectedNestedTablePropertyWrapper =
    new ReadOnlyObjectWrapper[NestedTableData](this, "selectedNestedTable")
  private val selectedRowPropertyImpl = new ObjectProperty[RowData](this, "selectedRow")
  private val selectedColumnPropertyImpl = new ObjectProperty[ColumnData](this, "selectedColumn")
  private val dirtyPropertyWrapper = new ReadOnlyBooleanWrapper(this, "dirty", false)
  private[file] val tagsProperty = new ObservableBuffer[Tag]()

  private[file] val activeViewProperty: ObjectProperty[TableContentView] =
    new ObjectProperty[TableContentView](this, "activeView")

  def activeView: TableContentView = activeViewProperty.value
  def activeView_=(value: TableContentView): Unit = activeViewProperty.value = value

  // row/column selection is owned by the active content view; these just mirror it
  activeViewProperty.onChange((_, _, nv) => {
    selectedRowPropertyImpl.unbind()
    selectedColumnPropertyImpl.unbind()
    selectedRowPropertyImpl.value = null
    selectedColumnPropertyImpl.value = null
    Option(nv).foreach { v =>
      selectedRowPropertyImpl.bind(v.selectedRowProperty)
      if v.columnsEditable then selectedColumnPropertyImpl.bind(v.selectedColumnProperty)
    }
  })

  def exampleRequest: Option[ExampleRequest] = exampleRequestProperty.value
  def exampleRequest_=(value: ExampleRequest): Unit = exampleRequestProperty.value = Option(
    if Option(value).isDefined then value else ExampleRequest(None, ExampleData())
  )

  def filePath: Option[Path] = exampleRequest.flatMap(_.path)
  def filePath_=(value: Path): Unit = exampleRequest =
    exampleRequest.map(_.copy(path = Some(value))).getOrElse(ExampleRequest(None, ExampleData()))

  def tableData: Seq[TableData] = exampleRequest.flatMap(_.exampleData.examples).getOrElse(Seq.empty)
  def nestedTableData: Seq[NestedTableData] = exampleRequest.flatMap(_.exampleData.nested).getOrElse(Seq.empty)

  def selectedTableProperty: ReadOnlyObjectProperty[TableData] = selectedTablePropertyWrapper.readOnlyProperty
  def selectedNestedTableProperty: ReadOnlyObjectProperty[NestedTableData] =
    selectedNestedTablePropertyWrapper.readOnlyProperty
  def selectedRowProperty: ReadOnlyObjectProperty[RowData] = selectedRowPropertyImpl
  def selectedColumnProperty: ReadOnlyObjectProperty[ColumnData] = selectedColumnPropertyImpl
  def dirtyProperty: ReadOnlyBooleanProperty = dirtyPropertyWrapper.readOnlyProperty
  def dirty: Boolean = dirtyProperty.value
  private def selectedTable: TableData = selectedTablePropertyWrapper.value

  def markClean(): Unit = dirtyPropertyWrapper.value = false

  exampleRequest = null
  exampleRequestProperty.onChange((_, _, nv) => {
    val exampleData = nv.map(_.exampleData).getOrElse(ExampleData())
    val singleTableTags = exampleData.examples.getOrElse(Seq.empty).map(_.tag).map(Tag(_, TagType.Single))
    val nestedTableTags = exampleData.nested.getOrElse(Seq.empty).map(_.tag).map(Tag(_, TagType.Nested))
    tagsProperty.setAll(singleTableTags ++ nestedTableTags*)
  })
  actionProperty.onChange((_, _, nv) =>
    if nv != Action.NoAction then {
      Option(activeView).foreach(_.action = nv)
      action = Action.NoAction
    }
  )
  setSkin(createDefaultSkin())

  def selectTable(value: String): Unit =
    tableData.find(_.tableProperties.tag == value) match {
      case Some(tableData) =>
        selectedNestedTablePropertyWrapper.value = null
        selectedTablePropertyWrapper.value = tableData
      case None => throw new RuntimeException(s"Table ($value) does not exists")
    }

  def selectNestedTable(value: String): Unit =
    nestedTableData.find(_.tag == value) match {
      case Some(nestedTableData) =>
        selectedTablePropertyWrapper.value = null
        selectedNestedTablePropertyWrapper.value = nestedTableData
      case None => throw new RuntimeException(s"Table ($value) does not exists")
    }

  def addTableData(value: TableData): Unit = {
    val maybePath = filePath
    exampleRequest = exampleRequest
      .map(request => request.copy(exampleData = request.exampleData.copy(examples = Some(tableData :+ value))))
      .getOrElse(ExampleRequest(maybePath, ExampleData(examples = Some(tableData :+ value))))
    dirtyPropertyWrapper.value = true
  }

  def addNestedTableData(value: NestedTableData): Unit = {
    val maybePath = filePath
    exampleRequest = exampleRequest
      .map(request => request.copy(exampleData = request.exampleData.copy(nested = Some(nestedTableData :+ value))))
      .getOrElse(ExampleRequest(maybePath, ExampleData(nested = Some(nestedTableData :+ value))))
    dirtyPropertyWrapper.value = true
  }

  private[file] def applyUpdatedTable(updatedTable: TableData): Unit = {
    updateTableData(updatedTable)
    selectedTablePropertyWrapper.value = updatedTable
    dirtyPropertyWrapper.value = true
  }

  private[file] def applyUpdatedNestedTable(updatedTable: NestedTableData): Unit = {
    updateNestedTableData(updatedTable)
    selectedNestedTablePropertyWrapper.value = updatedTable
    dirtyPropertyWrapper.value = true
  }

  private[file] def removeTableData(id: UUID): Unit = {
    exampleRequest = exampleRequest
      .map(request =>
        request.copy(exampleData =
          request
            .exampleData
            .copy(examples = Some(request.exampleData.examples.getOrElse(Seq.empty).filterNot(_.id == id)))
        )
      )
      .orNull
    if Option(selectedTablePropertyWrapper.value).exists(_.id == id) then selectedTablePropertyWrapper.value = null
    dirtyPropertyWrapper.value = true
  }

  private[file] def removeNestedTableData(id: UUID): Unit = {
    exampleRequest = exampleRequest
      .map(request =>
        request.copy(exampleData =
          request.exampleData.copy(nested = Some(request.exampleData.nested.getOrElse(Seq.empty).filterNot(_.id == id)))
        )
      )
      .orNull
    if Option(selectedNestedTablePropertyWrapper.value).exists(_.id == id) then
      selectedNestedTablePropertyWrapper.value = null
    dirtyPropertyWrapper.value = true
  }

  private def updateTableData(updatedTable: TableData): Unit = {
    val allData = ObservableBuffer.from(tableData)
    val index = allData.indexWhere(_.id == updatedTable.id, 0)
    if index > -1 then allData.update(index, updatedTable)
    exampleRequest = exampleRequest
      .map(_.copy(exampleData = exampleRequest.get.exampleData.copy(examples = Some(allData.toSeq))))
      .orNull
  }

  private def updateNestedTableData(updatedTable: NestedTableData): Unit = {
    val allData = ObservableBuffer.from(nestedTableData)
    val index = allData.indexWhere(_.id == updatedTable.id, 0)
    if index > -1 then allData.update(index, updatedTable)
    exampleRequest = exampleRequest
      .map(_.copy(exampleData = exampleRequest.get.exampleData.copy(nested = Some(allData.toSeq))))
      .orNull
  }

  override def createDefaultSkin(): Skin[?] = skin.ExampleFileGeneratorSkin(this)
}

object ExampleFileGeneratorView {
  def apply(): ExampleFileGeneratorView = new ExampleFileGeneratorView()
}
