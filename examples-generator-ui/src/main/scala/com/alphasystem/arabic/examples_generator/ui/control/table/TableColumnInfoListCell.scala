package com.alphasystem
package arabic
package examples_generator
package ui
package control
package table

import examples_generator.model.TableColumnInfo
import de.jensd.fx.glyphs.materialdesignicons.{MaterialDesignIcon, MaterialDesignIconView}
import javafx.scene.control.ListCell as JListCell
import scalafx.Includes.*
import scalafx.scene.control.Alert.AlertType
import scalafx.scene.control.ButtonBar.ButtonData
import scalafx.scene.control.{Alert, Button, ContentDisplay, Label, ListCell}
import scalafx.scene.layout.{HBox, Pane, Priority}

class TableColumnInfoListCell extends JListCell[TableColumnInfo] {

  private val hBox = new HBox()
  private val label = new Label("")
  private val pane = new Pane()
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
        case _ => // do nothing
      }
      event.consume()
    }
  }
  hBox.getChildren.addAll(label, pane, deleteButton)
  HBox.setHgrow(pane, Priority.Always)

  override def updateItem(item: TableColumnInfo, empty: Boolean): Unit = {
    super.updateItem(item, empty)
    setText(null)
    setGraphic(null)

    if !empty && Option(item).isDefined then {
      label.setText(item.stringValue)
      setGraphic(hBox)
    }
  }
}

object TableColumnInfoListCell {
  def apply(): ListCell[TableColumnInfo] = new ListCell(new TableColumnInfoListCell())
}
