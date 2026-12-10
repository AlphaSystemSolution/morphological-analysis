package com.alphasystem
package arabic
package cli

import arabic.model.ArabicLetterType.*
import arabic.morphologicalengine.conjugation.model.MorphologicalTermType.*
import arabic.morphologicalengine.conjugation.model.NamedTemplate.{ FormICategoryAGroupUTemplate, FormIVTemplate }
import arabic.morphologicalengine.conjugation.model.{ ConjugationInput, RootLetters }
import arabic.morphologicalengine.generator.model.ConjugationTemplate
import arabic.model.ArabicWord
import arabic.utils.{ ScriptType, VerseSearch }
import arabic.examples_generator.morphologicalchart.{
  ConjugationRequest,
  Conjugations,
  PairedConjugation,
  Settings,
  SingleConjugation,
  fromConjugations
}
import com.alphasystem.arabic.examples_generator.examples.NestedTableGenerator
import com.alphasystem.arabic.examples_generator.model.ColumnType.Other
import com.alphasystem.arabic.examples_generator.model.{
  ColumnData,
  NestedTableData,
  RowData,
  TableColumnInfo,
  TableData,
  TableProperties
}
import munit.FunSuite

import java.util.UUID

class ToolsTest extends FunSuite {

  test("testConjugations".ignore) {
    val conjugations = Conjugations(
      single = Some(
        Seq(
          SingleConjugation(
            tag = "test",
            settings = Settings(
              showPronouns = Some(true),
              showNumbers = Some(true),
              showGenders = Some(true)
            ),
            request = ConjugationRequest(
              morphologicalTermType = PastTense,
              conjugationInput = ConjugationInput(
                namedTemplate = FormICategoryAGroupUTemplate,
                rootLetters = RootLetters(firstRadical = Noon, secondRadical = Sad, thirdRadical = Ra)
              )
            )
          )
        )
      ),
      paired = Some(
        Seq(
          PairedConjugation(
            tag = "test",
            settings = Settings(
              showPronouns = Some(true),
              showNumbers = Some(true),
              showGenders = Some(true)
            ),
            right = Some(
              ConjugationRequest(
                morphologicalTermType = PastTense,
                conjugationInput = ConjugationInput(
                  namedTemplate = FormICategoryAGroupUTemplate,
                  rootLetters = RootLetters(firstRadical = Noon, secondRadical = Sad, thirdRadical = Ra)
                )
              )
            ),
            left = Some(
              ConjugationRequest(
                morphologicalTermType = PresentTense,
                conjugationInput = ConjugationInput(
                  namedTemplate = FormICategoryAGroupUTemplate,
                  rootLetters = RootLetters(firstRadical = Noon, secondRadical = Sad, thirdRadical = Ra),
                  verbalNounCodes = Seq("FormIV")
                )
              )
            )
          )
        )
      ),
      full = Some(
        Seq(
          ConjugationTemplate(
            tag = "test",
            inputs = Seq(
              ConjugationInput(
                namedTemplate = FormIVTemplate,
                rootLetters = RootLetters(firstRadical = Seen, secondRadical = Lam, thirdRadical = Meem),
                translation = Some("To submit"),
                verbalNounCodes = Seq.empty
              )
            )
          )
        )
      )
    )

    println(fromConjugations(conjugations))
  }

  test("NestedTable".ignore) {
    def createColumns(numOfColumns: Int) =
      (0 until numOfColumns).map(_ => TableColumnInfo(UUID.randomUUID(), width = 50))
    def createColumnData = ColumnData(UUID.randomUUID(), Other, "{nbsp}")
    def createRow(numOfColumns: Int) = RowData(UUID.randomUUID(), (0 until numOfColumns).map(_ => createColumnData))
    def createTable(numOfColumns: Int = 3, numOfRows: Int = 3) =
      TableData(
        UUID.randomUUID(),
        TableProperties("", createColumns(numOfColumns)),
        (0 until numOfRows).map(_ => createRow(numOfColumns))
      )

    val nestedTableData = NestedTableData("test", true, Seq(createTable(), createTable(), createTable()))
    val data = NestedTableGenerator.buildTable(nestedTableData, "").mkString(System.lineSeparator())
    println(data)
  }

  test("search".ignore) {
    val verseSearch = new VerseSearch()
    val text = verseSearch.searchVerse(ScriptType.Uthmani, 1, 1)
    println(text)
    println("_" * 25)
    println()
    verseSearch
      .getChapters
      .foreach(chapterInfo =>
        println(s"${chapterInfo.chapterName} (${chapterInfo.chapterNumber}) - ${chapterInfo.verseCount}")
      )
  }

  private def printHtmlCode(aw: ArabicWord): Unit = println(aw.htmlCode)
}
