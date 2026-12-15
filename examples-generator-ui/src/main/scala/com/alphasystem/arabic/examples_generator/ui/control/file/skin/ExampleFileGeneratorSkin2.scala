package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package skin

import examples_generator.model.{ ColumnData, TableProperties }
import control.column.ColumnEditorDialog
import control.file.single.SingleTableView
import control.table.TablePropertiesEditorDialog
import ui.model.{ Action, Tag, TagType }
import arabic.fx.ui.util.{ DefaultGap, DefaultInsets, createEmptyPanel, createLabel }
import javafx.scene.control.SkinBase
import scalafx.Includes.*
import scalafx.geometry.Pos
import scalafx.scene.layout.{ BorderPane, HBox, VBox }

private class ExampleFileGeneratorSkin2(control: ExampleFileGeneratorView2)
    extends SkinBase[ExampleFileGeneratorView2](control) {

  private val columnEditorDialog = ColumnEditorDialog()
  private val tablePropertiesEditorDialog = TablePropertiesEditorDialog(true)
  private val tagComboBox = TagComboBox(control.tagsProperty)
  private val singleTableView = SingleTableView()
  private var syncingTag = false

  tagComboBox
    .getSelectionModel
    .selectedItemProperty()
    .onChange((_, _, nv) => if !syncingTag then Option(nv).foreach(updateContent))

  singleTableView
    .selectedRowProperty
    .onChange((_, _, nv) => if Option(nv).isDefined then control.selectRow(nv) else control.clearRowSelection())

  singleTableView
    .selectedColumnProperty
    .onChange((_, _, nv) => if Option(nv).isDefined then control.selectColumn(nv) else control.clearColumnSelection())

  singleTableView
    .actionProperty
    .onChange((_, _, nv) => if nv != Action.NoAction then control.action = nv)

  control
    .actionProperty
    .onChange((_, _, nv) => {
      nv match {
        case Action.SelectColumn(columnData)     => editColumn(columnData)
        case Action.SelectTable(tableProperties) => editTable(tableProperties)
        case _                                   => // all mutations are rendered via the child view's tableData update
      }
    })

  control
    .exampleRequestProperty
    .onChange((_, _, _) => {
      val tags = control.tagsProperty
      val current = Option(tagComboBox.getSelectionModel.getSelectedItem).map(_.name)
      val target = current.flatMap(name => tags.find(_.name == name)).orElse(tags.find(_.tagType == TagType.Single))
      target.foreach { tag =>
        syncingTag = true
        try tagComboBox.getSelectionModel.select(tag)
        finally syncingTag = false
        updateContent(tag)
      }
    })

  private val tableTagContainer =
    new HBox() {
      spacing = DefaultGap
      alignment = Pos.CenterLeft
      children = Seq(createLabel("Tags:"), tagComboBox)
    }

  private val mainPane = {
    new VBox {
      spacing = DefaultGap
      padding = DefaultInsets
      delegate.getChildren.setAll(tableTagContainer, createEmptyPanel(100).delegate)
    }
  }

  getChildren.add(new BorderPane {
    center = mainPane
  })

  Option(tagComboBox.getSelectionModel.getSelectedItem).foreach(updateContent)

  private def updateContent(tag: Tag): Unit =
    tag.tagType match {
      case TagType.Single =>
        control
          .exampleRequest
          .flatMap(_.exampleData.examples)
          .getOrElse(Seq.empty)
          .find(_.tag == tag.name)
          .foreach { tableData =>
            control.selectTable(tag.name)
            singleTableView.selectRow(control.selectedRowProperty.value)
            singleTableView.selectColumn(control.selectedColumnProperty.value)
            singleTableView.tableData = tableData
            if !mainPane.getChildren.contains(singleTableView) then mainPane.getChildren.add(singleTableView)
          }
      case TagType.Nested =>
        // TODO: swap in the nested-table view; for now just remove the single view
        mainPane.getChildren.remove(singleTableView)
    }

  private def editColumn(columnData: ColumnData): Unit = {
    columnEditorDialog.setColumnData(columnData)
    columnEditorDialog.showAndWait() match {
      case Some(Some(columnData: ColumnData)) =>
        control.action = Action.UpdateColumn(columnData)
      case _ => // do nothing
    }
  }

  private def editTable(tableProperties: TableProperties): Unit = {
    tablePropertiesEditorDialog.setTableProperties(tableProperties)
    tablePropertiesEditorDialog.showAndWait() match {
      case Some(Some(tableProperties: TableProperties)) =>
        control.action = Action.UpdateTable(tableProperties)
      case _ => // do nothing
    }
  }
}

object ExampleFileGeneratorSkin2 {
  private[file] def apply(control: ExampleFileGeneratorView2): ExampleFileGeneratorSkin2 =
    new ExampleFileGeneratorSkin2(control)
}
