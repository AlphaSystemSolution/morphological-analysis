package com.alphasystem
package arabic
package fx
package ui

import de.jensd.fx.glyphs.{ GlyphIcon, GlyphIcons }
import javafx.scene.control.TextFormatter.Change
import scalafx.Includes.*
import scalafx.geometry.Insets
import scalafx.scene.{ Cursor, Node }
import scalafx.scene.control.{ Button, ContentDisplay, Label, MenuItem, TextField, TextFormatter, TitledPane, Tooltip }
import scalafx.scene.input.KeyCodeCombination
import scalafx.scene.layout.{ Pane, Region }

import java.nio.file.{ Path, Paths }
import java.util.function.UnaryOperator
import scala.util.Try

package object util {

  private val UserDirName: String = System.getProperty("user.dir", ".")
  val DefaultGap: Int = 10
  val DefaultIconSize = "2em"
  val DefaultInsets = Insets(DefaultGap, DefaultGap, DefaultGap, DefaultGap)
  val UserHome: String = System.getProperty("user.home", UserDirName)
  val UserDir: Path = Paths.get(UserDirName)
  val UserHomeDir: Path = Paths.get(UserHome)
  val EmDash: Char = '\u2014'

  private val positiveIntegerFieldFilter: UnaryOperator[Change] = (change: Change) => {
    val text = change.getControlNewText
    if text.matches("^$|^[1-9]\\d*$") then change // Accept the change
    else null // Reject the change
  }

  private val integerFieldFilter: UnaryOperator[Change] = (change: Change) => {
    val text = change.getControlNewText
    if text.matches("^$|^-?\\d+$") then change // Accept the change
    else null // Reject the change
  }

  def roundTo100(srcValue: Double): Double = ((srcValue.toInt + 99) / 100).toDouble * 100

  def createToolBarButton[T <: Enum[T] & GlyphIcons, V <: GlyphIcon[T]](
    icon: V,
    tooltipText: String,
    action: () => Unit
  ): Button =
    new Button() {
      graphic = icon
      contentDisplay = ContentDisplay.GraphicOnly
      tooltip = Tooltip(tooltipText)
      onAction = _ => action()
    }

  def createMenuItem[T <: Enum[T] & GlyphIcons, V <: GlyphIcon[T]](
    label: String,
    keyAccelerator: Option[KeyCodeCombination],
    icon: Option[V],
    action: () => Unit
  ): MenuItem = {
    require(label.nonEmpty || icon.isDefined)
    new MenuItem() {
      text = label
      graphic = icon.orNull
      accelerator = keyAccelerator.orNull
      onAction = _ => action()
    }
  }

  def createMenuItem(label: String, keyAccelerator: KeyCodeCombination, action: () => Unit): MenuItem =
    new MenuItem() {
      text = label
      accelerator = keyAccelerator
      onAction = _ => action()
    }

  def createMenuItem(label: String, action: () => Unit): MenuItem =
    new MenuItem() {
      text = label
      onAction = _ => action()
    }

  def createLabel(label: String): Label =
    new Label {
      text = label
      style = "-fx-font-weight: bold;"
      minWidth = Region.UsePrefSize
    }

  def createEmptyPanel(w: Double): Pane =
    new Pane {
      prefWidth = w
    }

  private def createFormattedTextField(filter: UnaryOperator[Change]) =
    new TextField {
      textFormatter = new TextFormatter[String](filter)
    }

  def createPositiveIntegerTextField: TextField = createFormattedTextField(positiveIntegerFieldFilter)

  def createIntegerTextField: TextField = createFormattedTextField(integerFieldFilter)

  def createTitledPane(
    displayText: String,
    displayContent: Node,
    expand: Boolean = true,
    collapse: Boolean = true
  ): TitledPane =
    new TitledPane() {
      text = displayText
      content = displayContent
      expanded = expand
      collapsible = collapse
      animated = true
    }

  extension (node: Node) {
    private def changeCursor(cursor: Cursor): Unit = Try(node.scene.value).foreach(_.setCursor(cursor))
    def waitCursor(): Unit = changeCursor(Cursor.Wait)
    def defaultCursor(): Unit = changeCursor(Cursor.Default)
  }

  extension (comboBox: javafx.scene.control.ComboBox[?]) {
    def scrollToSelectedOnShow(): Unit =
      comboBox
        .showingProperty()
        .addListener((_, _, showing) =>
          if showing.booleanValue() then {
            val index = comboBox.getSelectionModel.getSelectedIndex
            if index >= 0 then
              javafx
                .application
                .Platform
                .runLater(() =>
                  comboBox.getSkin match {
                    case skin: javafx.scene.control.skin.ComboBoxListViewSkin[?] =>
                      skin.getPopupContent match {
                        case listView: javafx.scene.control.ListView[?] =>
                          listView.scrollTo(math.max(0, index - 1))
                        case _ => ()
                      }
                    case _ => ()
                  }
                )
          }
        )
  }
}
