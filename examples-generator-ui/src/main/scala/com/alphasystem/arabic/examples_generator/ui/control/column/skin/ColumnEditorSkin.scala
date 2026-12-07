package com.alphasystem
package arabic
package examples_generator
package ui
package control
package column
package skin

import control.verse_selector.VerseSelectionDialog
import examples_generator.examples.HighLighter
import examples_generator.model.{
  Color,
  ColumnFormat,
  ColumnType,
  HighlightRange,
  HorizontalAlignment,
  TokenHighLight,
  VerseSearchResult,
  VerticalAlignment
}
import arabic.fx.ui.util.*
import javafx.geometry.NodeOrientation
import javafx.scene.control.SkinBase
import jfx.incubator.scene.control.richtext.RichTextArea
import jfx.incubator.scene.control.richtext.model.{ ContentChange, RichTextModel, StyleAttributeMap }
import javafx.scene.paint.{ Color => FxColor }
import org.controlsfx.control.ToggleSwitch
import scalafx.beans.property.StringProperty
import scalafx.collections.ObservableBuffer
import scalafx.Includes.*
import scalafx.application.Platform
import scalafx.geometry.NodeOrientation.RightToLeft
import scalafx.geometry.{ Orientation, Pos }
import scalafx.scene.control.SelectionMode.Single
import scalafx.scene.control.{
  Accordion,
  Button,
  ComboBox,
  ListView,
  ScrollPane,
  RadioButton,
  Separator,
  TextField,
  ToggleGroup
}
import javafx.scene.layout.Region
import scalafx.scene.layout.{ BorderPane, GridPane, Priority, VBox }

import java.util.UUID
import scala.util.Try

class ColumnEditorSkin private (control: ColumnEditorView) extends SkinBase[ColumnEditorView](control) {

  private val verseSelectionDialog = VerseSelectionDialog()
  private val columnTypeComboBox = new ComboBox[ColumnType](ColumnType.values.toSeq)
  control.columnTypeProperty.bindBidirectional(columnTypeComboBox.valueProperty())

  private val textModel = new RichTextModel()
  private val textArea = new RichTextArea(textModel)
  textArea.setEditable(false)
  textArea.setWrapText(true)
  textArea.setPrefSize(600, 120)
  textArea.setMinHeight(120)

  private val textValue = new StringProperty("")
  control.textProperty.bindBidirectional(textValue)
  private var rendering = false
  private def getAreaText = (0 until textModel.size()).map(textModel.getPlainText).mkString("\n")
  textModel.addListener((_: ContentChange) => {
    if !rendering then {
      val text = getAreaText
      if text != textValue.value then textValue.value = text
    }
  })

  private val DefaultHighlightBackground = FxColor.YELLOW
  private def renderText(): Unit = {
    val text = Option(textValue.value).getOrElse("")
    val offsets = HighLighter.highlightOffsets(text, control.highlightsProperty.toList)
    val styles = Array.fill[Option[Option[Color]]](text.length)(None)
    offsets.foreach((start, end, color) => (start until end).foreach(i => styles(i) = Some(color)))
    rendering = true
    try {
      textArea.clear()
      var i = 0
      while i < text.length do {
        val style = styles(i)
        val end = (i until text.length).find(j => styles(j) != style).getOrElse(text.length)
        val chunk = text.substring(i, end)
        style match {
          case None        => textArea.appendText(chunk)
          case Some(color) =>
            val builder = StyleAttributeMap.builder()
            color.filter(_ != Color.Default) match {
              case Some(c) => builder.setTextColor(FxColor.web(c.value))
              case None    => builder.setBackground(DefaultHighlightBackground)
            }
            textArea.appendText(chunk, builder.build())
        }
        i = end
      }
    } finally rendering = false
  }
  textValue.onChange((_, _, nv) => {
    if Option(nv).getOrElse("") != getAreaText then renderText()
  })
  control.highlightsProperty.onChange((_, _) => renderText())
  private def setAreaFont(font: javafx.scene.text.Font): Unit =
    textArea.setStyle(s"-fx-font-family: '${font.getFamily}'; -fx-font-size: ${font.getSize}px;")

  private val group = new ToggleGroup()

  private val rawTextRadioButton = new RadioButton {
    toggleGroup = group
    selected = true
  }
  rawTextRadioButton
    .selectedProperty()
    .onChange((_, _, nv) => {
      textValue.value = ""
      if nv then Platform.runLater(() => textArea.requestFocus())
    })

  private val selectVerseRadioButton = new RadioButton {
    toggleGroup = group
  }
  private val selectVerseButton = new Button {
    text = "Select Verse(s) ..."
    disable = true
    onAction = event => {
      verseSelectionDialog.reset()
      control.verseSearchResult.foreach(verseSelectionDialog.setDialogContent)
      verseSelectionDialog.showAndWait() match {
        case Some(Some(result: VerseSearchResult)) => control.verseSearchResult = Some(result)
        case _                                     => // do nothing
      }
      event.consume()
    }
  }
  selectVerseRadioButton
    .selectedProperty()
    .onChange((_, _, nv) => {
      selectVerseButton.disable = !nv
      textValue.value = ""
    })
  control
    .verseSearchResultProperty
    .onChange((_, _, nv) => {
      selectVerseRadioButton.selected = nv.nonEmpty
    })
  textArea.editableProperty().bind(rawTextRadioButton.selectedProperty())
  columnTypeComboBox
    .valueProperty()
    .onChange((_, _, nv) => {
      nv match {
        case ColumnType.Translation | ColumnType.Other =>
          textArea.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT)
          setAreaFont(preferences.englishFont(20))
        case _ =>
          textArea.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT)
          setAreaFont(preferences.arabicFont)
      }
    })

  private val colSpanTextField = createPositiveIntegerTextField
  control.colSpanProperty.bindBidirectional(colSpanTextField.textProperty())

  private val rowSpanTextField = createPositiveIntegerTextField
  control.rowSpanProperty.bindBidirectional(rowSpanTextField.textProperty())

  private val horizontalAlignmentComboBox = new ComboBox[HorizontalAlignment](HorizontalAlignment.values.toSeq)
  control.horizontalAlignmentProperty.bindBidirectional(horizontalAlignmentComboBox.valueProperty())

  private val verticalAlignmentComboBox = new ComboBox[VerticalAlignment](VerticalAlignment.values.toSeq)
  control.verticalAlignmentProperty.bindBidirectional(verticalAlignmentComboBox.valueProperty())

  private val useParagraphStyleToggleSwitch = new ToggleSwitch()
  control.useParagraphStyleProperty.bindBidirectional(useParagraphStyleToggleSwitch.selectedProperty())
  private val columnFormatComboBox = new ComboBox[ColumnFormat](ColumnFormat.values.toSeq)
  control.columnFormatProperty.bindBidirectional(columnFormatComboBox.valueProperty())
  control
    .columnTypeProperty
    .onChange((_, _, nv) => {
      if nv == ColumnType.Other then {
        columnFormatComboBox.disable = false
      } else {
        control.columnFormat = ColumnFormat.Default
        columnFormatComboBox.disable = true
      }
    })

  private val locationStartTextField = createPositiveIntegerTextField
  private val locationEndTextField = createIntegerTextField

  private val tokenStartComboBox = new ComboBox[String](Seq(s" $EmDash "))
  private val tokenStartText = new TextField() {
    text = getSelectedTokenText(tokenStartComboBox.getSelectionModel.getSelectedIndex, false)
    font = preferences.arabicFont(20)
    editable = false
    nodeOrientation = RightToLeft
  }
  private val tokenEndComboBox = new ComboBox[String](Seq(s" $EmDash "))
  private val tokenEndText = new TextField() {
    text = getSelectedTokenText(tokenEndComboBox.getSelectionModel.getSelectedIndex, true)
    font = preferences.arabicFont(20)
    editable = false
    nodeOrientation = RightToLeft
  }
  textValue
    .onChange((_, _, nv) => {
      val tokensLength = if Option(nv).isEmpty || nv.trim.isBlank then 0 else nv.split(" ").length
      tokenStartComboBox.items = createComboBoxItem(tokensLength)
      tokenEndComboBox.items = createComboBoxItem(tokensLength)
    })
  tokenStartComboBox
    .getSelectionModel
    .selectedIndexProperty()
    .onChange((_, _, nv) => {
      val selectedIndex = nv.intValue()
      if selectedIndex > 0 then {
        tokenStartText.text = getSelectedTokenText(selectedIndex, false)
        tokenEndComboBox.getSelectionModel.select(selectedIndex)
      }
    })
  tokenEndComboBox
    .valueProperty()
    .onChange((_, _, nv) => {
      tokenEndText.text = getSelectedTokenText(Try(nv.toInt).toOption.getOrElse(0), true)
    })

  tokenEndComboBox
    .getSelectionModel
    .selectedIndexProperty()
    .onChange((_, _, nv) => {
      val endTokenIndex = nv.intValue()
      val startTokenIndex = tokenStartComboBox.getSelectionModel.getSelectedIndex
      if startTokenIndex == 0 then tokenEndComboBox.getSelectionModel.select(0)
      else if endTokenIndex > 0 && endTokenIndex < startTokenIndex then
        tokenEndComboBox.getSelectionModel.select(startTokenIndex)
    })

  private def createComboBoxItem(tokensLength: Int) = {
    val items = s" $EmDash " +: (1 to tokensLength).map(_.toString)
    new ObservableBuffer[String]().addAll(items)
  }

  private def getSelectedTokenText(index: Int, endToken: Boolean) = {
    val tokens = textValue.value.split(" ")
    val i = if index <= 0 && endToken then tokens.length - 1 else if index <= 0 && !endToken then 0 else index - 1
    tokens(i)
  }

  private val saveHighlightButton = new Button {
    text = "Save Highlight"
    disable = true
    onAction = event => {
      saveHighlight()
      event.consume()
    }
  }
  saveHighlightButton.disableProperty().bind(control.textProperty.isEmpty)

  private val clearHighlightButton = new Button {
    text = "Clear Highlight"
    onAction = event => {
      resetHighlight()
      event.consume()
    }
  }

  private val colorComboBox = new ComboBox[Color](Color.values.toSeq)
  colorComboBox.cellFactory = (_: ListView[Color]) => ColorListCell()
  colorComboBox.setButtonCell(new ColorListCell)
  colorComboBox.getSelectionModel.selectFirst()

  private var highlightId = UUID.randomUUID()
  private val highlightsList = new ListView[HighlightRange](control.highlightsProperty)
  highlightsList.cellFactory = (_: ListView[HighlightRange]) => HighlightsListCell()
  highlightsList.getSelectionModel.selectionMode = Single
  highlightsList.setMinHeight(5 * 24 + 2)
  highlightsList.setPrefHeight(5 * 24 + 2)
  highlightsList.setMaxHeight(5 * 24 + 2)
  highlightsList
    .getSelectionModel
    .selectedItemProperty()
    .onChange((_, _, nv) => {
      if Option(nv).isDefined then {
        highlightId = nv.id
        tokenStartComboBox.getSelectionModel.select(nv.tokenStart.index)
        val index = nv.tokenEnd.index
        tokenEndComboBox.getSelectionModel.select(if index <= 0 then 0 else index)
        locationStartTextField.text = nv.tokenStart.locationIndex.map(_.toString).getOrElse("")
        locationEndTextField.text = nv.tokenEnd.locationIndex.map(_.toString).getOrElse("")
        colorComboBox.value = nv.color.getOrElse(Color.Default)
      }
    })

  private val textPane = {
    val gridPane = new GridPane {
      styleClass = ObservableBuffer("border")
      vgap = DefaultGap
      hgap = DefaultGap
      alignment = Pos.Center
      padding = DefaultInsets
    }

    gridPane.add(createLabel("Text:"), 0, 0)
    gridPane.add(textArea, 1, 0, 3, 1)
    gridPane.setMinHeight(Region.USE_PREF_SIZE)
    gridPane
  }

  private val columnEditPane = {
    val gridPane = new GridPane {
      styleClass = ObservableBuffer("border")
      vgap = DefaultGap
      hgap = DefaultGap
      alignment = Pos.Center
      padding = DefaultInsets
    }

    var row = 0

    gridPane.add(createLabel("Column Type:"), 0, row)
    gridPane.add(columnTypeComboBox, 1, row)

    row += 1
    gridPane.add(createLabel("Enter text manually"), 0, row)
    gridPane.add(rawTextRadioButton, 1, row)
    gridPane.add(createLabel("Search Quranic verse:"), 2, row)
    gridPane.add(selectVerseRadioButton, 3, row)

    row += 1
    gridPane.add(createEmptyPanel(100), 0, row)
    gridPane.add(selectVerseButton, 1, row)

    row += 1
    gridPane.add(createLabel("Column Content Format:"), 0, row)
    gridPane.add(columnFormatComboBox, 1, row)

    row += 1
    gridPane.add(createLabel("Column Settings:"), 0, row)

    row += 1
    gridPane.add(Separator(Orientation.Horizontal), 0, row, 4, 1)

    row += 1
    gridPane.add(createLabel("Column span:"), 0, row)
    gridPane.add(colSpanTextField, 1, row)
    gridPane.add(createLabel("Row span:"), 2, row)
    gridPane.add(rowSpanTextField, 3, row)

    row += 1
    gridPane.add(createLabel("Horizontal Alignment:"), 0, row)
    gridPane.add(horizontalAlignmentComboBox, 1, row)
    gridPane.add(createLabel("Vertical Alignment:"), 2, row)
    gridPane.add(verticalAlignmentComboBox, 3, row)

    row += 1
    gridPane.add(createLabel("Use Paragraph Style:"), 0, row)
    gridPane.add(useParagraphStyleToggleSwitch, 1, row)

    gridPane
  }

  private val highlightsPane = {
    val gridPane = new GridPane {
      styleClass = ObservableBuffer("border")
      vgap = DefaultGap
      hgap = DefaultGap
      alignment = Pos.Center
      padding = DefaultInsets
    }

    var row = 0
    gridPane.add(createLabel("Token Start Index:"), 0, row)
    gridPane.add(tokenStartComboBox, 1, row)
    gridPane.add(createLabel("Token Start Text:"), 2, row)
    gridPane.add(tokenStartText, 3, row)

    row += 1
    gridPane.add(createLabel("Token End Index:"), 0, row)
    gridPane.add(tokenEndComboBox, 1, row)
    gridPane.add(createLabel("Token End Text:"), 2, row)
    gridPane.add(tokenEndText, 3, row)

    row += 1
    gridPane.add(createLabel("Location Start Index:"), 0, row)
    gridPane.add(locationStartTextField, 1, row)
    gridPane.add(createLabel("Location End Index:"), 2, row)
    gridPane.add(locationEndTextField, 3, row)

    row += 1
    gridPane.add(createLabel("Highlight Color:"), 0, row)
    gridPane.add(colorComboBox, 1, row)

    row += 1
    gridPane.add(createEmptyPanel(100), 0, row)
    gridPane.add(saveHighlightButton, 1, row)
    gridPane.add(clearHighlightButton, 2, row)

    row += 1
    gridPane.add(createLabel("Highlights:"), 0, row)
    gridPane.add(highlightsList, 1, row, 4, 1)

    row += 1
    gridPane.add(Separator(Orientation.Horizontal), 0, row, 4, 1)

    gridPane
  }

  private val mainPane = {
    val sections = Seq(
      createTitledPane("Column Editor", columnEditPane, expand = false),
      createTitledPane("Highlights Editor", highlightsPane, expand = false)
    )
    val accordion = new Accordion() {
      panes = sections
      expandedPane = sections.head
    }
    val accordionScrollPane = new ScrollPane {
      content = accordion
      fitToWidth = true
      hbarPolicy = ScrollPane.ScrollBarPolicy.Never
    }
    val vbox = new VBox() {
      padding = DefaultInsets
      spacing = DefaultGap
      children = Seq(textPane, accordionScrollPane)
    }
    VBox.setVgrow(textPane, Priority.Never)
    VBox.setVgrow(accordionScrollPane, Priority.Always)
    new BorderPane {
      center = vbox
      BorderPane.setAlignment(vbox, Pos.Center)
    }
  }

  getChildren.addAll(mainPane)

  private def saveHighlight(): Unit = {
    val tokenStartIndex = tokenStartComboBox.getSelectionModel.getSelectedIndex
    val endIndex = tokenEndComboBox.getSelectionModel.getSelectedIndex
    val tokenEndIndex = if endIndex <= 0 then -1 else endIndex

    val locationStartIndex = Try(locationStartTextField.text.value.toInt).getOrElse(0)
    val locationEndIndex = Try(locationEndTextField.text.value.toInt).getOrElse(-1)

    val tokenStart = TokenHighLight(
      index = tokenStartIndex,
      locationIndex = if locationStartIndex == 0 then None else Some(locationStartIndex)
    )
    val tokenEnd = TokenHighLight(
      index = tokenEndIndex,
      locationIndex = if locationStartIndex == 0 then None else Some(locationEndIndex)
    )
    val color = colorComboBox.value.value

    val highlightRange = HighlightRange(
      id = highlightId,
      tokenStart = tokenStart,
      tokenEnd = tokenEnd,
      color = if Color.Default == color then None else Some(color)
    )
    val index = control.highlightsProperty.indexWhere(_.id == highlightId, 0)
    if index == -1 then {
      // create new
      control.highlightsProperty.add(highlightRange)
    } else {
      // update existing
      control.highlightsProperty.update(index, highlightRange)
    }

    resetHighlight()
  }

  def reset(): Unit = {
    columnTypeComboBox.getSelectionModel.selectFirst()
    textValue.value = ""
    rawTextRadioButton.selected = true
    colSpanTextField.text = "1"
    rowSpanTextField.text = "1"
    horizontalAlignmentComboBox.value = HorizontalAlignment.Default
    verticalAlignmentComboBox.value = VerticalAlignment.Default
    control.highlightsProperty.clear()
    resetHighlight()
  }

  private def resetHighlight(): Unit = {
    highlightId = UUID.randomUUID()
    highlightsList.getSelectionModel.clearSelection()
    tokenStartComboBox.getSelectionModel.selectFirst()
    tokenEndComboBox.getSelectionModel.selectFirst()
    locationStartTextField.text = ""
    locationEndTextField.text = ""
    tokenStartText.text = ""
    tokenEndText.text = ""
    colorComboBox.getSelectionModel.selectFirst()
  }
}

object ColumnEditorSkin {
  private[column] def apply(control: ColumnEditorView): ColumnEditorSkin = new ColumnEditorSkin(control)
}
