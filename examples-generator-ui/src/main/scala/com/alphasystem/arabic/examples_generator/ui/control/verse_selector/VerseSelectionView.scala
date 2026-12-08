package com.alphasystem
package arabic
package examples_generator
package ui
package control
package verse_selector

import ui.model.{ TokenRange, VerseRange, VerseSearchRequest }
import ui.service.{ GetChaptersInfoService, VerseSearchService }
import arabic.model.{ ArabicLetterType, ArabicWord }
import arabic.morphologicalanalysis.ui.service.NoOpRequest
import arabic.utils.{ ChapterInfo, ScriptType, VerseResult }
import examples_generator.model.VerseSearchResult
import javafx.scene.control.{ Control, Skin }
import scalafx.beans.property.{ BooleanProperty, ObjectProperty, ReadOnlyStringWrapper }
import scalafx.collections.ObservableBuffer

class VerseSelectionView extends Control {

  private val getChaptersInfoService = GetChaptersInfoService(this)
  private val verseSearchService = VerseSearchService(this)
  private[verse_selector] val scriptTypeProperty = ObjectProperty[ScriptType](this, "scriptType", ScriptType.Simple)
  private[verse_selector] val chaptersProperty = ObservableBuffer[ChapterInfo]()
  private[verse_selector] val selectedChapterProperty = ObjectProperty[ChapterInfo](this, "selectedChapter")
  private[verse_selector] val verseRangeProperty = ObjectProperty[VerseRange](this, "verseRange")
  private[verse_selector] val tokenRangeProperty = ObjectProperty[TokenRange](this, "tokenRange")
  private[verse_selector] val appendChapterReferenceProperty = BooleanProperty(true)
  private[verse_selector] val moveChapterReferenceToNextLineProperty = BooleanProperty(true)
  private[verse_selector] val verseTextProperty = ReadOnlyStringWrapper("")
  private[verse_selector] val selectedTextProperty = ReadOnlyStringWrapper("")
  private[verse_selector] var pendingSelection: Option[VerseSearchResult] = None
  private var lastVerseSearchRequest: Option[VerseSearchRequest] = None

  scriptType = ScriptType.Simple
  setSkin(createDefaultSkin())
  getChaptersInfoService.executeService(NoOpRequest())
  verseRangeProperty.onChange((_, _, nv) => {
    if Option(nv).isDefined && Option(selectedChapter).isDefined then {
      searchVerses(scriptType, selectedChapter.chapterNumber, nv.startVerseNumber, nv.endVerseNumber)
    }
  })
  scriptTypeProperty.onChange((_, _, nv) => {
    if Option(nv).isDefined && Option(selectedChapter).isDefined && Option(verseRange).isDefined then
      searchVerses(nv, selectedChapter.chapterNumber, verseRange.startVerseNumber, verseRange.endVerseNumber)
  })

  def scriptType: ScriptType = scriptTypeProperty.value
  private[verse_selector] def scriptType_=(value: ScriptType): Unit = scriptTypeProperty.value = value

  def selectedChapter: ChapterInfo = selectedChapterProperty.value
  private[verse_selector] def selectedChapter_=(value: ChapterInfo): Unit = selectedChapterProperty.value = value

  def verseRange: VerseRange = verseRangeProperty.value
  private[verse_selector] def verseRange_=(value: VerseRange): Unit = verseRangeProperty.value = value

  def tokenRange: TokenRange = tokenRangeProperty.value
  private[verse_selector] def tokenRange_=(value: TokenRange): Unit = tokenRangeProperty.value = value

  def verseText: String = verseTextProperty.value
  private def verseText_=(value: String): Unit = verseTextProperty.value = value

  def selectedText: String = selectedTextProperty.value
  private[verse_selector] def selectedText_=(value: String): Unit = selectedTextProperty.value = value

  def appendChapterReference: Boolean = appendChapterReferenceProperty.value
  private[verse_selector] def appendChapterReference_=(value: Boolean): Unit = appendChapterReferenceProperty.value =
    value

  def moveChapterReferenceToNextLine: Boolean = moveChapterReferenceToNextLineProperty.value
  private[verse_selector] def moveChapterReferenceToNextLine_=(value: Boolean): Unit =
    moveChapterReferenceToNextLineProperty.value = value

  def chapters: Seq[ChapterInfo] = chaptersProperty.toSeq

  def setInitialSelection(result: VerseSearchResult): Unit = {
    pendingSelection = Some(result)
    appendChapterReference = result.appendChapterReference
    moveChapterReferenceToNextLine = result.moveChapterReferenceToNextLine.getOrElse(false)
    if chapters.nonEmpty then {
      chapters.find(_.chapterNumber == result.chapterNumber) match {
        case Some(chapterInfo) =>
          selectedChapter = chapterInfo
          scriptType = result.scriptType.getOrElse(ScriptType.Simple)
        case None => pendingSelection = None
      }
    }
  }

  def reset(): Unit = {
    pendingSelection = None
    lastVerseSearchRequest = None
    // clear current state so that change listeners fire even if defaults equal the current values
    selectedChapter = null
    verseText = null
    selectedText = ""
    tokenRange = null
    appendChapterReference = true
    moveChapterReferenceToNextLine = false
    scriptType = ScriptType.Simple
    chapters.headOption.foreach(selectedChapter = _)
  }

  def updateChapters(chapterInfos: Seq[ChapterInfo]): Unit = {
    chaptersProperty.clear()
    chaptersProperty.addAll(chapterInfos)
    pendingSelection match {
      case Some(result) =>
        chapterInfos.find(_.chapterNumber == result.chapterNumber) match {
          case Some(chapterInfo) => selectedChapter = chapterInfo
          case None              =>
            pendingSelection = None
            selectedChapter = chapterInfos.head
        }
      case None => selectedChapter = chapterInfos.head
    }
  }

  def updateSelectedText(selectedVerses: Seq[VerseResult]): Unit = {
    val matchesLatestRequest = Option(selectedChapter).isDefined && lastVerseSearchRequest.exists { request =>
      selectedVerses.nonEmpty &&
      selectedChapter.chapterNumber == request.chapterNumber &&
      selectedVerses.head.verseNumber == request.startVerseIndex &&
      selectedVerses.last.verseNumber == request.endVerseIndex
    }
    if !matchesLatestRequest then return

    val text = selectedVerses.foldLeft(ArabicWord()) { case (result, VerseResult(verseNumber, text)) =>
      val currentWord = ArabicWord(text)
      val updatedResult = if result.isEmpty then result.concat(currentWord) else result.concatWithSpace(currentWord)
      updatedResult.concatWithSpace(ArabicWord(ArabicLetterType.EndOfAyah))
    }
    verseText = text.unicode
    selectedText = text.unicode
  }

  private def searchVerses(scriptType: ScriptType, chapterNumber: Int, startVerseNumber: Int, endVerseNumber: Int)
    : Unit = {
    val request = VerseSearchRequest(scriptType, chapterNumber, startVerseNumber, endVerseNumber)
    lastVerseSearchRequest = Some(request)
    verseSearchService.executeService(request)
  }

  override def createDefaultSkin(): Skin[?] = skin.VerseSelectionSkin(this)
}

object VerseSelectionView {
  def apply(): VerseSelectionView = new VerseSelectionView()
}
