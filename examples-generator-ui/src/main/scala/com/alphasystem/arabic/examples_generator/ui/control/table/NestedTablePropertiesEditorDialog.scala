package com.alphasystem
package arabic
package examples_generator
package ui
package control
package table

import arabic.fx.ui.util.{ DefaultGap, DefaultInsets, createLabel }
import examples_generator.model.NestedTableData
import scalafx.Includes.*
import scalafx.application.JFXApp3
import scalafx.scene.control.ButtonBar.ButtonData
import scalafx.scene.control.{ ButtonType, CheckBox, Dialog, TextField }
import scalafx.scene.layout.GridPane

class NestedTablePropertiesEditorDialog extends Dialog[Option[(String, Boolean)]] {

  private val tagField = new TextField()
  private val unbreakableCheckBox = new CheckBox()
  private val okButtonType = new ButtonType("OK", ButtonData.OKDone)

  initOwner(JFXApp3.Stage)
  title = "Edit Nested Table"
  headerText = "Edit nested table properties."
  dialogPane().buttonTypes = Seq(okButtonType, ButtonType.Cancel)
  dialogPane().content = new GridPane {
    hgap = DefaultGap
    vgap = DefaultGap
    padding = DefaultInsets
    add(createLabel("Tag:"), 0, 0)
    add(tagField, 1, 0)
    add(createLabel("Unbreakable table:"), 0, 1)
    add(unbreakableCheckBox, 1, 1)
  }

  dialogPane().lookupButton(okButtonType).disableProperty().bind(tagField.text.isEmpty)

  resultConverter = dialogButtonType =>
    if dialogButtonType == okButtonType then Some((tagField.text.value.trim, unbreakableCheckBox.selected.value))
    else None

  def setNestedTable(value: NestedTableData): Unit = {
    tagField.text = value.tag
    unbreakableCheckBox.selected = value.unbreakable
  }
}

object NestedTablePropertiesEditorDialog {
  def apply(): NestedTablePropertiesEditorDialog = new NestedTablePropertiesEditorDialog()
}
