package com.alphasystem
package arabic
package examples_generator
package ui
package control
package verse_selector
package skin

import arabic.fx.ui.util.*
import arabic.morphologicalanalysis.ui.{ ArabicSupportEnumComboBox, EnumComboBox }
import arabic.model.{ ArabicLabel, ArabicWord }
import arabic.morphologicalanalysis.ui.ListType.LABEL_ONLY
import arabic.model.ArabicLetterType.EndOfAyah
import com.alphasystem.arabic.utils.ScriptType
import ui.model.{ TokenRange, VerseRange }
import scalafx.Includes.*
import javafx.scene.control.SkinBase
import org.controlsfx.control.ToggleSwitch
import scalafx.application.Platform
import scalafx.collections.ObservableBuffer
import scalafx.geometry.NodeOrientation.RightToLeft
import scalafx.geometry.{ Insets, Pos }
import scalafx.scene.control.{ ComboBox, TextArea }
import scalafx.scene.layout.{ BorderPane, ColumnConstraints, GridPane }

class VerseSelectionSkin private[verse_selector] (control: VerseSelectionView)
    extends SkinBase[VerseSelectionView](control) {

  private val verseStartComboBox = ArabicSupportEnumComboBox(Array.empty[ArabicLabel[Int]], LABEL_ONLY)
  private val verseEndComboBox = ArabicSupportEnumComboBox(Array.empty[ArabicLabel[Int]], LABEL_ONLY)
  verseStartComboBox.nodeOrientation = RightToLeft
  verseStartComboBox.disable = true
  verseEndComboBox.nodeOrientation = RightToLeft
  verseEndComboBox.disable = true
  private val tokenStartCombobox = new ComboBox[Int](Seq.empty[Int])
  private val tokenEndCombobox = new ComboBox[Int](Seq.empty[Int])
  tokenStartCombobox.setDisable(true)
  tokenEndCombobox.setDisable(true)
  private val appendChapterReferenceCheckBox = new ToggleSwitch()
  control.appendChapterReferenceProperty.bindBidirectional(appendChapterReferenceCheckBox.selectedProperty)
  appendChapterReferenceCheckBox.setSelected(control.appendChapterReference)
  private val moveChapterReferenceToNextLineCheckBox = new ToggleSwitch()
  control
    .moveChapterReferenceToNextLineProperty
    .bindBidirectional(moveChapterReferenceToNextLineCheckBox.selectedProperty)
  moveChapterReferenceToNextLineCheckBox.setSelected(control.moveChapterReferenceToNextLine)
  private val selectedText = new TextArea {
    font = preferences.arabicFont(30)
    editable = true
    prefRowCount = 5
    prefColumnCount = 10
    nodeOrientation = RightToLeft
    wrapText = true
  }

  // make sure start verse index is equal or less than verse end index
  verseStartComboBox.valueProperty().onChange((_, _, nv) => updateStartAndEndVerseSelection(nv, verseEndComboBox))
  verseEndComboBox.valueProperty().onChange((_, _, nv) => updateStartAndEndVerseSelection(nv, verseStartComboBox))
  tokenStartCombobox.valueProperty().onChange((_, _, nv) => updateStartAndEndTokenSelection(nv, tokenEndCombobox))
  tokenEndCombobox.valueProperty().onChange((_, _, nv) => updateStartAndEndTokenSelection(nv, tokenStartCombobox))
  Seq[javafx.scene.control.ComboBox[?]](
    chaptersComboBox,
    verseStartComboBox,
    verseEndComboBox,
    tokenStartCombobox,
    tokenEndCombobox
  ).foreach(_.scrollToSelectedOnShow())

  control.selectedTextProperty.bindBidirectional(selectedText.textProperty())
  control
    .verseTextProperty
    .onChange((_, _, nv) => {
      if Option(nv).isDefined then {
        val tokensCount = nv.split(" ").length
        refreshTokenComboBox(tokenStartCombobox, tokensCount)
        refreshTokenComboBox(tokenEndCombobox, tokensCount)
        control.pendingSelection match {
          case Some(result)
              if Option(control.verseRange).isDefined &&
                control.selectedChapter.chapterNumber == result.chapterNumber &&
                control.verseRange.startVerseNumber == result.startVerseNumber &&
                control.verseRange.endVerseNumber == result.endVerseNumber =>
            tokenStartCombobox.getSelectionModel.select(result.startTokenIndex)
            tokenEndCombobox.getSelectionModel.select(result.endTokenIndex)
            // due to race condition, delay setting the selected text
            Platform.runLater(() => updateSelectedText(result.startTokenIndex, result.endTokenIndex))
            control.pendingSelection = None
          case Some(_) => () // wait for the correct chapter/verse text to load
          case None    => tokenEndCombobox.getSelectionModel.selectLast()
        }
      } else {
        clearTokenComboBox(tokenStartCombobox)
        clearTokenComboBox(tokenEndCombobox)
      }
    })
  tokenStartCombobox
    .valueProperty()
    .onChange((_, _, nv) => {
      if Option(nv).isDefined then {
        updateSelectedText(nv, tokenEndCombobox.getValue)
      }
    })
  tokenEndCombobox
    .valueProperty()
    .onChange((_, _, nv) => {
      if Option(nv).isDefined then {
        updateSelectedText(tokenStartCombobox.getValue, nv)
      }
    })

  getChildren.addAll(mainPane)

  private lazy val mainPane = {
    new BorderPane {
      center = gridPane
      BorderPane.setAlignment(gridPane, Pos.Center)
    }
  }

  private lazy val gridPane = {
    val labelColumnConstraint = new ColumnConstraints {
      percentWidth = -1
    }
    val comboBoxColumnConstraint = new ColumnConstraints {
      percentWidth = 35
    }
    val gridPane = new GridPane {
      styleClass = ObservableBuffer("border")
      vgap = 10
      hgap = 10
      alignment = Pos.Center
      padding = Insets(10, 10, 10, 10)
      columnConstraints =
        Seq(labelColumnConstraint, comboBoxColumnConstraint, labelColumnConstraint, comboBoxColumnConstraint)
    }

    var row = 0
    gridPane.add(createLabel("Script Type:"), 0, row)
    gridPane.add(scriptTypeComboBox, 1, row)

    row += 1
    gridPane.add(createLabel("Chapter:"), 0, row)
    gridPane.add(chaptersComboBox, 1, row)

    row += 1
    gridPane.add(createLabel("Verse start:"), 0, row)
    gridPane.add(verseStartComboBox, 1, row)

    gridPane.add(createLabel("Verse end:"), 2, row)
    gridPane.add(verseEndComboBox, 3, row)

    row += 1
    gridPane.add(createLabel("Token start:"), 0, row)
    gridPane.add(tokenStartCombobox, 1, row)

    gridPane.add(createLabel("Token end:"), 2, row)
    gridPane.add(tokenEndCombobox, 3, row)

    row += 1
    gridPane.add(createLabel("Append chapter reference:"), 0, row)
    gridPane.add(appendChapterReferenceCheckBox, 1, row)
    gridPane.add(createLabel("Move chapter reference to next line:"), 2, row)
    gridPane.add(moveChapterReferenceToNextLineCheckBox, 3, row)

    row += 1
    gridPane.add(createLabel("Selected verse(s):"), 0, row, 1, 1)
    gridPane.add(selectedText, 1, row, 3, 1)

    gridPane
  }

  private lazy val scriptTypeComboBox = EnumComboBox(ScriptType.values)
  scriptTypeComboBox.valueProperty().bindBidirectional(control.scriptTypeProperty)

  private lazy val chaptersComboBox = {
    val comboBox = ArabicSupportEnumComboBox(control.chapters.map(_.toArabicLabel).toArray, LABEL_ONLY)
    comboBox.disable = true
    comboBox.nodeOrientation = RightToLeft

    control.selectedChapterProperty.onChange { (_, _, nv) =>
      if Option(nv).isDefined then {
        comboBox.setValue(nv.toArabicLabel)
        refreshVerseComboBox(verseStartComboBox, nv.verseCount)
        refreshVerseComboBox(verseEndComboBox, nv.verseCount)
        control.pendingSelection.foreach { result =>
          verseStartComboBox.getSelectionModel.select(result.startVerseNumber - 1)
          verseEndComboBox.getSelectionModel.select(result.endVerseNumber - 1)
        }
      } else {
        clearVerseComboBox(verseStartComboBox)
        clearVerseComboBox(verseEndComboBox)
      }
      updateVerseText()
    }
    comboBox.valueProperty().onChange { (_, _, nv) =>
      if Option(nv).isDefined then {
        control.selectedChapter = nv.userData
      }
    }

    control.chaptersProperty.onChange { (_, changes) =>
      changes.foreach {
        case ObservableBuffer.Add(_, added) =>
          comboBox.getItems.addAll(added.map(_.toArabicLabel).toSeq*)
          if added.nonEmpty then {
            control.pendingSelection match {
              case Some(result) =>
                val index = result.chapterNumber - 1
                if index >= 0 && index < comboBox.getItems.size() then comboBox.getSelectionModel.select(index)
                else comboBox.setValue(added.head.toArabicLabel)
              case None => comboBox.setValue(added.head.toArabicLabel)
            }
          }
          if control.chapters.nonEmpty then comboBox.setDisable(false)

        case ObservableBuffer.Remove(_, removed) =>
          comboBox.getItems.removeAll(removed.map(_.toArabicLabel).toSeq*)
          comboBox.setValue(null)
          if control.chapters.isEmpty then {
            comboBox.setDisable(true)
            clearVerseComboBox(verseStartComboBox)
            clearVerseComboBox(verseEndComboBox)
          }

        case ObservableBuffer.Reorder(_, _, _) => ()
        case ObservableBuffer.Update(_, _)     => ()
      }
    }
    comboBox
  }

  private def refreshVerseComboBox(combobox: ArabicSupportEnumComboBox[ArabicLabel[Int]], verseCount: Int): Unit = {
    combobox.getItems.clear()
    if verseCount > 0 then {
      val items = (1 to verseCount).map(value => ArabicLabel[Int](value, value.toString, ArabicWord(value).unicode))
      combobox.getItems.addAll(items*)
      combobox.setValue(items.head)
    }
    combobox.setDisable(verseCount <= 0)
  }

  private def clearVerseComboBox(combobox: ArabicSupportEnumComboBox[ArabicLabel[Int]]): Unit = {
    combobox.getItems.clear()
    combobox.setDisable(true)
  }

  private def refreshTokenComboBox(combobox: ComboBox[Int], tokenCount: Int): Unit = {
    combobox.getItems.clear()
    if tokenCount > 0 then {
      val items = 1 to tokenCount
      combobox.getItems.addAll(items*)
      combobox.setValue(items.head)
    }
    combobox.setDisable(tokenCount <= 0)
  }

  private def clearTokenComboBox(combobox: ComboBox[Int]): Unit = {
    combobox.getItems.clear()
    combobox.setDisable(true)
  }

  private def updateStartAndEndVerseSelection(
    selectedValue: ArabicLabel[Int],
    otherCombobox: ArabicSupportEnumComboBox[ArabicLabel[Int]]
  ): Unit = {
    if Option(selectedValue).isDefined then {
      val selectedStartIndex = verseStartComboBox.getSelectionModel.getSelectedIndex
      val selectedEndIndex = verseEndComboBox.getSelectionModel.getSelectedIndex
      if selectedEndIndex < selectedStartIndex then verseEndComboBox.getSelectionModel.select(selectedStartIndex)
    } else otherCombobox.getSelectionModel.selectFirst()

    updateVerseText()
  }

  private def updateVerseText(): Unit = {
    control.verseRange = null
    val startValue = verseStartComboBox.getValue
    val endValue = verseEndComboBox.getValue
    if Option(startValue).isDefined && Option(endValue).isDefined then {
      control.verseRange = VerseRange(startValue.userData, endValue.userData)
    }
  }

  private def updateStartAndEndTokenSelection(
    selectedValue: Int,
    otherCombobox: ComboBox[Int]
  ): Unit = {
    if Option(selectedValue).isDefined then {
      val selectedStartIndex = tokenStartCombobox.getSelectionModel.getSelectedIndex
      val selectedEndIndex = tokenEndCombobox.getSelectionModel.getSelectedIndex
      if selectedEndIndex < selectedStartIndex then tokenEndCombobox.getSelectionModel.select(selectedStartIndex + 1)
    } else otherCombobox.getSelectionModel.selectFirst()
  }

  private def updateSelectedText(startTokenIndex: Int, endTokenIndex: Int): Unit = {
    val verseText = control.verseText
    if Option(verseText).isDefined then {
      val tokens = verseText.split(" ")
      val tokensLength = tokens.length
      var subText = tokens.slice(startTokenIndex - 1, endTokenIndex).mkString(" ")
      if endTokenIndex < tokensLength then subText += " " + ArabicWord(EndOfAyah).unicode
      control.selectedText = subText
      control.tokenRange = TokenRange(startTokenIndex, endTokenIndex)
    }
  }
}

object VerseSelectionSkin {
  private[verse_selector] def apply(control: VerseSelectionView) = new VerseSelectionSkin(control)
}
