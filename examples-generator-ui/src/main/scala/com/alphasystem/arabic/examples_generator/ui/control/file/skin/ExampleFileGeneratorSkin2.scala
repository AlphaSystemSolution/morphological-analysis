package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package skin

import arabic.fx.ui.util.{ DefaultGap, DefaultInsets, createEmptyPanel, createLabel }
import com.alphasystem.arabic.examples_generator.ui.control.file.single.SingleTableView
import com.alphasystem.arabic.examples_generator.ui.model.{ Tag, TagType }
import javafx.scene.control.SkinBase
import scalafx.scene.layout.{ BorderPane, HBox, VBox }
import scalafx.Includes.*
import scalafx.geometry.Pos

private class ExampleFileGeneratorSkin2(control: ExampleFileGeneratorView2)
    extends SkinBase[ExampleFileGeneratorView2](control) {

  private val tagComboBox = TagComboBox(control.tagsProperty)
  private val singleTableView = SingleTableView()
  private var syncingTag = false

  tagComboBox
    .getSelectionModel
    .selectedItemProperty()
    .onChange((_, _, nv) => if !syncingTag then Option(nv).foreach(updateContent))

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
            singleTableView.tableData = tableData
            if !mainPane.getChildren.contains(singleTableView) then mainPane.getChildren.add(singleTableView)
          }
      case TagType.Nested =>
        // TODO: swap in the nested-table view; for now just remove the single view
        mainPane.getChildren.remove(singleTableView)
    }
}

object ExampleFileGeneratorSkin2 {
  private[file] def apply(control: ExampleFileGeneratorView2): ExampleFileGeneratorSkin2 =
    new ExampleFileGeneratorSkin2(control)
}
