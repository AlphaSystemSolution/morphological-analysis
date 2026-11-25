package com.alphasystem
package arabic
package morphologicalanalysis
package ui
package control
package keyboard

import arabic.fx.ui.util.UIUserPreferences
import arabic.model.ArabicLetterType
import javafx.geometry.Insets
import javafx.scene.control.{ Control, Skin }
import scalafx.beans.property.{ DoubleProperty, ObjectProperty }
import scalafx.scene.text.Font

class ArabicKeyBoardView(using preferences: UIUserPreferences) extends Control {

  val fontProperty: ObjectProperty[Font] = ObjectProperty[Font](this, "font", preferences.arabicFont)
  private[keyboard] val spacingProperty = new DoubleProperty(this, "spacing", 5)
  private[keyboard] val selectedLabelWidthProperty = new DoubleProperty(this, "selectedLabelWidth", 32)
  private[keyboard] val selectedLabelHeightProperty = new DoubleProperty(this, "selectedLabelHeight", 32)
  private[keyboard] val keyboardButtonWidthProperty = new DoubleProperty(this, "keyboardButtonWidth", 48)
  private[keyboard] val keyboardButtonHeightProperty = new DoubleProperty(this, "keyboardButtonHeight", 36)
  val selectedLabelProperty: ObjectProperty[Option[ArabicLetterType]] =
    ObjectProperty[Option[ArabicLetterType]](this, "selectedLabel")

  selectedLabel = None
  setPadding(Insets(5, 5, 5, 5))
  setStyle("-fx-base: beige;")
  setSkin(createDefaultSkin())

  def font: Font = fontProperty.value
  def font_=(value: Font): Unit = fontProperty.value = value

  def spacing: Double = spacingProperty.value
  def spacing_=(value: Double): Unit = spacingProperty.value = value

  def selectedLabelWidth: Double = selectedLabelWidthProperty.value
  def selectedLabelWidth_=(value: Double): Unit = selectedLabelWidthProperty.value = value

  def selectedLabelHeight: Double = selectedLabelHeightProperty.value
  def selectedLabelHeight_=(value: Double): Unit = selectedLabelHeightProperty.value = value

  def keyboardButtonWidth: Double = keyboardButtonWidthProperty.value
  def keyboardButtonWidth_=(value: Double): Unit = keyboardButtonWidthProperty.value = value

  def keyboardButtonHeight: Double = keyboardButtonHeightProperty.value
  def keyboardButtonHeight_=(value: Double): Unit = keyboardButtonHeightProperty.value = value

  def selectedLabel: Option[ArabicLetterType] = selectedLabelProperty.value
  def selectedLabel_=(value: Option[ArabicLetterType]): Unit = selectedLabelProperty.value = value

  override def createDefaultSkin(): Skin[?] = skin.ArabicKeyBoardSkin(this)
}

object ArabicKeyBoardView {
  def apply()(using preferences: UIUserPreferences): ArabicKeyBoardView = new ArabicKeyBoardView()
}
