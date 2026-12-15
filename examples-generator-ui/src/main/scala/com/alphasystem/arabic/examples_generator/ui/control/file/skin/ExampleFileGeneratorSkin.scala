package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package skin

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
  private var syncingTag = false

  singleTableView.onTableUpdated = control.applyUpdatedTable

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
            control.activeView = singleTableView
            control.selectTable(tag.name)
            if singleTableView.tableData ne tableData then singleTableView.tableData = tableData
            if !mainPane.getChildren.contains(singleTableView) then mainPane.getChildren.add(singleTableView)
          }
      case TagType.Nested =>
        // TODO: swap in the nested-table view; for now just remove the single view
        mainPane.getChildren.remove(singleTableView)
    }
}

object ExampleFileGeneratorSkin {
  private[file] def apply(control: ExampleFileGeneratorView): ExampleFileGeneratorSkin =
    new ExampleFileGeneratorSkin(control)
}
