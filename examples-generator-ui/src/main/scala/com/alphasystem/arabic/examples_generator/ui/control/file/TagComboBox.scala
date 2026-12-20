package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

import com.alphasystem.arabic.examples_generator.ui.model.Tag
import scalafx.scene.control.ComboBox
import javafx.scene.control.{ ContentDisplay, ListCell, ListView, ComboBox as JComboBox }
import scalafx.collections.ObservableBuffer

class TagComboBox(tags: ObservableBuffer[Tag]) extends JComboBox[Tag] {

  import TagComboBox.*

  setItems(tags)
  setCellFactory((_: ListView[Tag]) => new TagListCell())
  setButtonCell(new TagListCell())
  getSelectionModel.select(0)
}

object TagComboBox {
  def apply(tags: ObservableBuffer[Tag]): ComboBox[Tag] = new ComboBox(new TagComboBox(tags))

  private class TagListCell extends ListCell[Tag] {

    setContentDisplay(ContentDisplay.TEXT_ONLY)

    override def updateItem(item: Tag, empty: Boolean): Unit = {
      super.updateItem(item, empty)
      setText(null)
      if item != null && !empty then setText(item.name)
    }
  }
}
