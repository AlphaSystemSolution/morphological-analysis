package com.alphasystem
package arabic
package morphologicalengine
package persistence
package nitrite

import arabic.model.ArabicLetterType.*
import arabic.persistence.DatabaseSettings
import com.alphasystem.arabic.examples_generator.morphologicalchart.RootInfo
import morphologicalengine.conjugation.builder.ConjugationBuilder
import morphologicalengine.conjugation.model.OutputFormat.Unicode
import arabic.examples_generator.morphologicalchart.updateRootInfo
import morphologicalengine.conjugation.forms.noun.VerbalNoun
import morphologicalengine.conjugation.model.NamedTemplate.{
  FormICategoryAGroupATemplate,
  FormICategoryIGroupATemplate,
  FormIIITemplate
}
import morphologicalengine.conjugation.model.RootLetters
import munit.FunSuite

import java.nio.file.Files

class NitriteDatabaseSpec extends FunSuite {

  private val db = NitriteDatabase()
  private val conjugationBuilder = ConjugationBuilder()

  private val defaultRootLetters = RootLetters(firstRadical = Fa, secondRadical = Ain, thirdRadical = Lam)
  private val defaultRootInfo = RootInfo(
    rootLetters = defaultRootLetters,
    family = FormICategoryAGroupATemplate,
    baseTranslation = "To do",
    verbalNounCodes = Seq(VerbalNoun.FormIV1.code)
  )
  private val otherRootInfo = defaultRootInfo.copy(family = FormIIITemplate)
  private val thirdRootInfo = RootInfo(
    rootLetters = RootLetters(firstRadical = Fa, secondRadical = Ha, thirdRadical = Meem),
    family = FormICategoryIGroupATemplate,
    baseTranslation = "To understand",
    verbalNounCodes = Seq(VerbalNoun.FormIV1.code)
  )

  test("Insert new record") {
    db.rootInfoCollection.upsert(defaultRootInfo)
    val maybeRootInfo = db.rootInfoCollection.findRootInfo(defaultRootInfo.rootLetters, defaultRootInfo.family)
    assert(maybeRootInfo.isDefined)
    assert(maybeRootInfo.get == defaultRootInfo)
  }

  test("Insert a different record") {
    db.rootInfoCollection.upsert(otherRootInfo)
    val maybeRootInfo = db.rootInfoCollection.findRootInfo(otherRootInfo.rootLetters, otherRootInfo.family)
    assert(maybeRootInfo.isDefined)
    assert(maybeRootInfo.get == otherRootInfo)
  }

  test("Insert record with same first radical") {
    db.rootInfoCollection.upsert(thirdRootInfo)
    val maybeRootInfo = db.rootInfoCollection.findRootInfo(thirdRootInfo.rootLetters, thirdRootInfo.family)
    assert(maybeRootInfo.isDefined)
    assert(maybeRootInfo.get == thirdRootInfo)
  }

  test("Find by root letters") {
    val rootInfos = db.rootInfoCollection.findByRootLetters(defaultRootLetters)
    assert(rootInfos.size == 2)
    assert(rootInfos == Seq(defaultRootInfo, otherRootInfo))
  }

  test("Find by first radical") {
    val rootInfos = db.rootInfoCollection.findByFirstRadical(Fa)
    assert(rootInfos.size == 3)
    assert(rootInfos == Seq(defaultRootInfo, otherRootInfo, thirdRootInfo))
  }

  test("Open file-based NitriteDatabase") {
    val tempDir = Files.createTempDirectory("nitrite-test")
    tempDir.toFile.deleteOnExit()
    val fileDb = NitriteDatabase(tempDir, DatabaseSettings("test.db", None, None))
    fileDb.rootInfoCollection.upsert(defaultRootInfo)
    val found = fileDb.rootInfoCollection.findRootInfo(defaultRootInfo.rootLetters, defaultRootInfo.family)
    assert(found.isDefined)
    assert(found.get == defaultRootInfo)
    fileDb.close()
  }

  test("Update record with morphological chart") {
    val morphologicalChart = conjugationBuilder.doConjugation(
      input = defaultRootInfo.toConjugationInput,
      outputFormat = Unicode
    )
    val updatedRootInfo = morphologicalChart.updateRootInfo(defaultRootInfo)
    db.rootInfoCollection.upsert(updatedRootInfo)
    val maybeRootInfo = db.rootInfoCollection.findRootInfo(updatedRootInfo.rootLetters, updatedRootInfo.family)
    assert(maybeRootInfo.isDefined)
    assert(maybeRootInfo.get == updatedRootInfo)
  }

  override def afterAll(): Unit = {
    db.close()
  }
}
