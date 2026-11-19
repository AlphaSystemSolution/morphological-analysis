package com.alphasystem
package arabic
package morphologicalanalysis
package ui
package control
package keyboard
package skin

import arabic.fx.ui.util.UIUserPreferences
import arabic.model.ArabicLetterType
import ui.{ ArabicLabelToggleGroup, ArabicLabelView }
import javafx.event.EventHandler
import javafx.scene.control.SkinBase
import scalafx.Includes.*
import scalafx.scene.control.Button
import scalafx.scene.layout.{ BorderPane, FlowPane, Region, VBox }
import scalafx.scene.text.Text

private class ArabicKeyBoardSkin(control: ArabicKeyBoardView)(using preferences: UIUserPreferences)
    extends SkinBase[ArabicKeyBoardView](control) {

  private val row1 = Seq(
    ArabicLetterType.Ddad,
    ArabicLetterType.Sad,
    ArabicLetterType.Tha,
    ArabicLetterType.Qaf,
    ArabicLetterType.Fa,
    ArabicLetterType.Ghain,
    ArabicLetterType.Ain,
    ArabicLetterType.Ha,
    ArabicLetterType.Kha,
    ArabicLetterType.Hha,
    ArabicLetterType.Jeem,
    ArabicLetterType.TaMarbuta
  )

  private val row2 = Seq(
    ArabicLetterType.Sheen,
    ArabicLetterType.Seen,
    ArabicLetterType.Ya,
    ArabicLetterType.Ba,
    ArabicLetterType.Lam,
    ArabicLetterType.Alif,
    ArabicLetterType.Ta,
    ArabicLetterType.Noon,
    ArabicLetterType.Meem,
    ArabicLetterType.Kaf,
    ArabicLetterType.Tatweel,
    ArabicLetterType.Tatweel
  )

  private val row3 = Seq(
    ArabicLetterType.YaHamzaAbove,
    ArabicLetterType.WawHamzaAbove,
    ArabicLetterType.AlifMaksura,
    ArabicLetterType.Hamza,
    ArabicLetterType.Dtha,
    ArabicLetterType.Tta,
    ArabicLetterType.Thal,
    ArabicLetterType.Dal,
    ArabicLetterType.Zain,
    ArabicLetterType.Ra,
    ArabicLetterType.Waw,
    ArabicLetterType.Tatweel
  )

  private val group = ArabicLabelToggleGroup("root-letters-keyboard")
  private val labels = Array.ofDim[ArabicLabelView](4)

  getChildren.addAll(initializeSkin)

  private def initializeSkin = {
    val vbox = new VBox() {
      padding = control.getPadding
      spacing = control.spacing
      focusTraversable = true
      styleClass = Seq("arabic-popup")
    }

    vbox.paddingProperty().bind(control.paddingProperty())
    vbox.spacingProperty().bind(control.spacingProperty)

    // initialize label group
    initializeLabelGroup()

    val thirdRow = {
      val pane = createRow(row3)
      pane.children.addOne(createClearButton())
      pane
    }

    vbox.children = Seq(createRow(row1), createRow(row2), thirdRow)
    new BorderPane() {
      center = vbox
    }
  }

  private def initializeLabelGroup(): Unit = {
    group.multipleSelect = false
    group.width = control.selectedLabelWidth
    group.height = control.selectedLabelHeight
    group.font = control.font
    group.widthProperty.bind(control.selectedLabelWidthProperty)
    group.heightProperty.bind(control.selectedLabelHeightProperty)
    group.fontProperty.bind(control.fontProperty)
  }

  private def createRow(values: Seq[ArabicLetterType]) = {
    val pane = new FlowPane() {
      hgap = control.spacing
      minWidth = 700
    }
    pane.hgapProperty().bind(control.spacingProperty)
    values.foreach { letter =>
      pane.getChildren.addOne(createKeyBoardButton(letter))
    }
    pane
  }

  private def createKeyBoardButton(letter: ArabicLetterType) = {
    val button = new Button() {
      style = control.getStyle

      private val d = letter == ArabicLetterType.Tatweel
      disable = d

      prefWidth = control.keyboardButtonWidth
      prefHeight = control.keyboardButtonHeight
      minWidth = Region.UsePrefSize
      minHeight = Region.UsePrefSize
      maxWidth = Region.UsePrefSize
      maxHeight = Region.UsePrefSize
      onAction = event => clickKeyboardButtonAction(letter)

      if !d then {
        val text = new Text(letter.label) {
          font = control.font
        }
        text.fontProperty().bind(control.fontProperty)
        graphic = text
      }
    }
    button.prefWidthProperty().bind(control.keyboardButtonWidthProperty)
    button.prefHeightProperty().bind(control.keyboardButtonHeightProperty)

    button
  }

  private def clickKeyboardButtonAction(letter: ArabicLetterType): Unit = {
    val selectedLabel: ArabicLabelView = group.selectedLabel
    selectedLabel.label = letter
    selectedLabel.select = false
  }

  private def createClearButton() = {
    new Button() {
      text = "    Clear   "
      style = control.getStyle
      prefWidth = control.keyboardButtonWidth * 2 + control.spacing
      prefHeight = control.keyboardButtonHeight
      minWidth = Region.UsePrefSize
      minHeight = Region.UsePrefSize
      maxWidth = Region.UsePrefSize
      maxHeight = Region.UsePrefSize

      control.keyboardButtonWidthProperty.onChange((_, _, nv) => minWidth = nv.doubleValue() * 2 + control.spacing)
      control.spacingProperty.onChange((_, _, nv) => minWidth = control.keyboardButtonWidth * 2 + nv.doubleValue())
      control.keyboardButtonHeightProperty.onChange((_, _, nv) => minHeight = nv.doubleValue())
    }
  }
}

object ArabicKeyBoardSkin {
  private[keyboard] def apply(control: ArabicKeyBoardView)(using preferences: UIUserPreferences): ArabicKeyBoardSkin =
    new ArabicKeyBoardSkin(control)
}
