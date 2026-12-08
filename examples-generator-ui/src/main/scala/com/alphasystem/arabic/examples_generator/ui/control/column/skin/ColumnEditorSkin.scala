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
import javafx.beans.binding.Bindings
import javafx.scene.control.SkinBase
import javafx.scene.paint.{ Color => FxColor }
import jfx.incubator.scene.control.richtext.{ SyntaxDecorator, TextPos }
import jfx.incubator.scene.control.richtext.CodeArea
import jfx.incubator.scene.control.richtext.model.{
  CodeTextModel,
  ContentChange,
  ParagraphDirection,
  RichParagraph,
  StyleAttributeMap
}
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

  private val textArea = new CodeArea()
  textArea.setEditable(false)
  textArea.setWrapText(true)

  private val textValue = new StringProperty("")
  control.textProperty.bindBidirectional(textValue)
  textArea
    .getModel
    .addListener((_: ContentChange) => {
      val text = textArea.getText
      if text != textValue.value then textValue.value = text
    })
  textValue.onChange((_, _, nv) => {
    val text = Option(nv).getOrElse("")
    if text != textArea.getText then textArea.setText(text)
  })

  private val DefaultHighlightTextColor = "#D2691E"
  private var paragraphDirection = ParagraphDirection.LEFT_TO_RIGHT
  private val highlightDecorator = new SyntaxDecorator {
    override def createRichParagraph(model: CodeTextModel, index: Int): RichParagraph = {
      val paragraphs = (0 until model.size()).map(model.getPlainText)
      val fullText = paragraphs.mkString("\n")
      val paragraphStart = paragraphs.take(index).map(_.length + 1).sum
      val text = paragraphs(index)
      val offsets = HighLighter
        .highlightOffsets(fullText, control.highlightsProperty.toList)
        .map((start, end, color) => (start - paragraphStart, end - paragraphStart, color))
        .filter((start, end, _) => end > 0 && start < text.length)
        .map((start, end, color) => (math.max(start, 0), math.min(end, text.length), color))
      val styles = Array.fill[Option[Option[Color]]](text.length)(None)
      offsets.foreach((start, end, color) => (start until end).foreach(i => styles(i) = Some(color)))
      val builder = RichParagraph.builder()
      if text.isEmpty then builder.addSegment("")
      var i = 0
      while i < text.length do {
        val style = styles(i)
        val end = (i until text.length).find(j => styles(j) != style).getOrElse(text.length)
        val chunk = text.substring(i, end)
        style match {
          case Some(color) =>
            color.filter(_ != Color.Default) match {
              case Some(c) =>
                builder.addSegment(chunk, StyleAttributeMap.builder().setTextColor(FxColor.web(c.value)).build())
              case None =>
                builder.addSegment(
                  chunk,
                  StyleAttributeMap
                    .builder()
                    .setTextColor(FxColor.web(DefaultHighlightTextColor))
                    .setUnderline(true)
                    .build()
                )
            }
          case None => builder.addSegment(chunk)
        }
        i = end
      }
      builder.setParagraphAttributes(
        StyleAttributeMap.builder().setParagraphDirection(paragraphDirection).build()
      )
      builder.build()
    }

    override def handleChange(
      model: CodeTextModel,
      start: TextPos,
      end: TextPos,
      charsTop: Int,
      linesAdded: Int,
      charsBottom: Int
    ): Unit = {}
  }

  textArea.setSyntaxDecorator(highlightDecorator)

  private def refreshTextArea(): Unit =
    textArea.getModel match {
      case model: CodeTextModel => model.fireStyleChangeEvent(TextPos.ZERO, model.getDocumentEnd)
      case _                    =>
    }

  control.highlightsProperty.onChange((_, _) => refreshTextArea())

  private val group = new ToggleGroup()

  private val rawTextRadioButton = new RadioButton {
    toggleGroup = group
    selected = true
  }
  rawTextRadioButton
    .selectedProperty()
    .onChange((_, _, nv) => {
      textValue.value = ""
      if nv then {
        control.verseSearchResult = None
        Platform.runLater(() => textArea.requestFocus())
      }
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
  textArea
    .editableProperty()
    .bind(Bindings.createBooleanBinding(() => control.verseSearchResult.isEmpty, control.verseSearchResultProperty))
  columnTypeComboBox
    .valueProperty()
    .onChange((_, _, nv) => {
      nv match {
        case ColumnType.Translation | ColumnType.Other =>
          paragraphDirection = ParagraphDirection.LEFT_TO_RIGHT
          textArea.setFont(preferences.englishFont(20))
        case _ =>
          paragraphDirection = ParagraphDirection.RIGHT_TO_LEFT
          textArea.setFont(preferences.arabicFont)
      }
      refreshTextArea()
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

  private val locationStartComboBox = new ComboBox[String](Seq(s" $EmDash "))
  private val locationEndComboBox = new ComboBox[String](Seq(s" $EmDash "))
  locationStartComboBox.getSelectionModel.selectFirst()
  locationEndComboBox.getSelectionModel.selectFirst()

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
      refreshStartLocations()
      refreshEndLocations()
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
      refreshStartLocations()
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
      refreshEndLocations()
    })

  private def tokenCount = Option(textValue.value).filter(!_.isBlank).map(_.split(" ").length).getOrElse(0)

  private def locationLength(tokenIndex: Int, endToken: Boolean) =
    if tokenCount == 0 || (tokenIndex <= 0 && !endToken) then 0 else getSelectedTokenText(tokenIndex, endToken).length

  private def sameToken = {
    val startIndex = tokenStartComboBox.getSelectionModel.getSelectedIndex
    val endIndex = tokenEndComboBox.getSelectionModel.getSelectedIndex
    startIndex > 0 && (endIndex == startIndex || (endIndex <= 0 && startIndex == tokenCount))
  }

  private def refreshStartLocations(): Unit = {
    locationStartComboBox.items = createComboBoxItem(
      locationLength(tokenStartComboBox.getSelectionModel.getSelectedIndex, false)
    )
    locationStartComboBox.getSelectionModel.selectFirst()
  }

  private def refreshEndLocations(): Unit = {
    locationEndComboBox.items = createComboBoxItem(
      locationLength(tokenEndComboBox.getSelectionModel.getSelectedIndex, true)
    )
    locationEndComboBox.getSelectionModel.selectFirst()
  }

  private def selectLocation(comboBox: ComboBox[String], index: Int): Unit =
    comboBox.getSelectionModel.select(if index > 0 && index < comboBox.items.value.size then index else 0)

  locationStartComboBox
    .getSelectionModel
    .selectedIndexProperty()
    .onChange((_, _, nv) => {
      val startLocation = nv.intValue()
      val endLocation = locationEndComboBox.getSelectionModel.getSelectedIndex
      if sameToken && startLocation > 0 && endLocation > 0 && endLocation < startLocation then
        locationEndComboBox.getSelectionModel.select(startLocation)
    })
  locationEndComboBox
    .getSelectionModel
    .selectedIndexProperty()
    .onChange((_, _, nv) => {
      val endLocation = nv.intValue()
      val startLocation = locationStartComboBox.getSelectionModel.getSelectedIndex
      if sameToken && startLocation > 0 && endLocation > 0 && endLocation < startLocation then
        locationEndComboBox.getSelectionModel.select(startLocation)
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
        selectLocation(locationStartComboBox, nv.tokenStart.locationIndex.getOrElse(0))
        selectLocation(locationEndComboBox, nv.tokenEnd.locationIndex.getOrElse(0))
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
    gridPane.add(textArea, 0, 1)
    textArea.setPrefSize(700, 160)
    textArea.setMinHeight(160)
    textArea.setMaxWidth(Double.MaxValue)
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
    gridPane.add(locationStartComboBox, 1, row)
    gridPane.add(createLabel("Location End Index:"), 2, row)
    gridPane.add(locationEndComboBox, 3, row)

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

    val locationStartIndex = math.max(locationStartComboBox.getSelectionModel.getSelectedIndex, 0)
    val locationEndIndex = math.max(locationEndComboBox.getSelectionModel.getSelectedIndex, 0) match {
      case 0 => -1
      case i => i
    }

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
    locationStartComboBox.getSelectionModel.selectFirst()
    locationEndComboBox.getSelectionModel.selectFirst()
    tokenStartText.text = ""
    tokenEndText.text = ""
    colorComboBox.getSelectionModel.selectFirst()
  }
}

object ColumnEditorSkin {
  private[column] def apply(control: ColumnEditorView): ColumnEditorSkin = new ColumnEditorSkin(control)
}
