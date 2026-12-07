package com.alphasystem
package arabic
package examples_generator
package ui
package control
package table

import examples_generator.model.TableColumnInfo
import de.jensd.fx.glyphs.materialdesignicons.{ MaterialDesignIcon, MaterialDesignIconView }
import javafx.scene.control.ListCell as JListCell
import scalafx.Includes.*
import scalafx.scene.control.Alert.AlertType
import scalafx.scene.control.ButtonBar.ButtonData
import scalafx.scene.control.{ Alert, Button, ContentDisplay, Label, ListCell }
import scalafx.scene.layout.{ HBox, Pane, Priority }

class TableColumnInfoListCell extends JListCell[TableColumnInfo] {

  private val hBox = new HBox()
  private val label = new Label("")
  private val pane = new Pane()
  private val moveUpButton = new Button {
    graphic = new MaterialDesignIconView(MaterialDesignIcon.ARROW_UP_BOLD_BOX)
    contentDisplay = ContentDisplay.GraphicOnly
    tooltip = "Move up"
    onAction = event => {
      moveItem(getIndex - 1)
      event.consume()
    }
  }
  private val moveDownButton = new Button {
    graphic = new MaterialDesignIconView(MaterialDesignIcon.ARROW_DOWN_BOLD_BOX)
    contentDisplay = ContentDisplay.GraphicOnly
    tooltip = "Move down"
    onAction = event => {
      moveItem(getIndex + 1)
      event.consume()
    }
  }
  private val deleteButton = new Button {
    graphic = new MaterialDesignIconView(MaterialDesignIcon.DELETE)
    contentDisplay = ContentDisplay.GraphicOnly
    tooltip = "Delete column info"
    onAction = event => {
      new Alert(AlertType.Confirmation) {
        title = "Delete Column"
        headerText = "Are you sure you want to delete this column?"
        contentText = "This action cannot be undone."
      }.showAndWait() match {
        case Some(buttonType) if buttonType.buttonData == ButtonData.OKDone => getListView.getItems.remove(getItem)
        case _                                                              => // do nothing
      }
      event.consume()
    }
  }
  hBox.getChildren.addAll(label, pane, moveUpButton, moveDownButton, deleteButton)
  HBox.setHgrow(pane, Priority.Always)

  override def updateItem(item: TableColumnInfo, empty: Boolean): Unit = {
    super.updateItem(item, empty)
    setText(null)
    setGraphic(null)

    if !empty && Option(item).isDefined then {
      label.setText(item.stringValue)
      moveUpButton.setDisable(getIndex <= 0)
      moveDownButton.setDisable(getIndex >= getListView.getItems.size - 1)
      setGraphic(hBox)
    }
  }

  private def moveItem(to: Int): Unit = {
    val items = getListView.getItems
    val from = getIndex
    if to >= 0 && to < items.size && from >= 0 && from < items.size then {
      items.set(from, items.set(to, items.get(from)))
      getListView.getSelectionModel.select(to)
      getListView.scrollTo(to)
    }
  }
}

object TableColumnInfoListCell {
  def apply(): ListCell[TableColumnInfo] = new ListCell(new TableColumnInfoListCell())
}
