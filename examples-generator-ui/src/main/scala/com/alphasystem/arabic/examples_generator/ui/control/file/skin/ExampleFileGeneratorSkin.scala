package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package skin

import control.file.nested.NestedTableView
import control.file.single.SingleTableView
import ui.model.{ Tag, TagType }
import arabic.fx.ui.util.{ DefaultGap, DefaultInsets, createEmptyPanel, createLabel }
import javafx.scene.control.SkinBase
import scalafx.Includes.*
import scalafx.geometry.Pos
import scalafx.scene.layout.{ BorderPane, HBox, VBox }

private class ExampleFileGeneratorSkin(control: ExampleFileGeneratorView)
    extends SkinBase[ExampleFileGeneratorView](control) {

  private val tagComboBox = TagComboBox(control.tagsProperty)
  private val singleTableView = SingleTableView()
  private val nestedTableView = NestedTableView()
  private var syncingTag = false

  singleTableView.onTableUpdated = control.applyUpdatedTable
  singleTableView.onRemoveTable = control.removeTableData
  singleTableView.existingTags = () => control.tagsProperty.map(_.name).toSeq
  nestedTableView.onNestedTableUpdated = control.applyUpdatedNestedTable
  nestedTableView.onRemoveNestedTable = control.removeNestedTableData
  nestedTableView.existingTags = () => control.tagsProperty.map(_.name).toSeq

  tagComboBox
    .getSelectionModel
    .selectedItemProperty()
    .onChange((_, _, nv) => if !syncingTag then Option(nv).foreach(updateContent))

  control.selectedTableProperty.onChange { (_, _, nv) =>
    Option(nv).foreach { table =>
      val tag = control.tagsProperty.find(_.name == table.tag).getOrElse(Tag(table.tag, TagType.Single))
      syncingTag = true
      try tagComboBox.getSelectionModel.select(tag)
      finally syncingTag = false
      updateContent(tag)
    }
  }

  control.selectedNestedTableProperty.onChange { (_, _, nv) =>
    Option(nv).foreach { nestedTable =>
      val tag = control.tagsProperty.find(_.name == nestedTable.tag).getOrElse(Tag(nestedTable.tag, TagType.Nested))
      syncingTag = true
      try tagComboBox.getSelectionModel.select(tag)
      finally syncingTag = false
      updateContent(tag)
    }
  }

  control
    .exampleRequestProperty
    .onChange((_, _, _) => {
      val tags = control.tagsProperty
      val current = Option(tagComboBox.getSelectionModel.getSelectedItem).map(_.name)
      val target = current.flatMap(name => tags.find(_.name == name)).orElse(tags.headOption)
      target match {
        case Some(tag) =>
          syncingTag = true
          try tagComboBox.getSelectionModel.select(tag)
          finally syncingTag = false
          updateContent(tag)
        case None =>
          control.activeView = null
          mainPane.getChildren.remove(singleTableView)
          mainPane.getChildren.remove(nestedTableView)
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
            control.activeView = singleTableView
            control.selectTable(tag.name)
            if singleTableView.tableData ne tableData then singleTableView.tableData = tableData
            mainPane.getChildren.remove(nestedTableView)
            if !mainPane.getChildren.contains(singleTableView) then mainPane.getChildren.add(singleTableView)
          }
      case TagType.Nested =>
        control
          .exampleRequest
          .flatMap(_.exampleData.nested)
          .getOrElse(Seq.empty)
          .find(_.tag == tag.name)
          .foreach { nestedTableData =>
            control.activeView = nestedTableView
            if nestedTableView.nestedTable ne nestedTableData then nestedTableView.nestedTable = nestedTableData
            if !control.selectedNestedTableProperty.value.eq(nestedTableData) then control.selectNestedTable(tag.name)
            mainPane.getChildren.remove(singleTableView)
            if !mainPane.getChildren.contains(nestedTableView) then mainPane.getChildren.add(nestedTableView)
          }
    }
}

object ExampleFileGeneratorSkin {
  private[file] def apply(control: ExampleFileGeneratorView): ExampleFileGeneratorSkin =
    new ExampleFileGeneratorSkin(control)
}
