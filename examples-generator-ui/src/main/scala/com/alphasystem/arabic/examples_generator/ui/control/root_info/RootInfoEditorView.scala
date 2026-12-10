package com.alphasystem
package arabic
package examples_generator
package ui
package control
package root_info

import arabic.morphologicalanalysis.ui.RootLettersKeyBoardView.DefaultRootLetters
import arabic.morphologicalengine.conjugation.forms.{ Form, NounSupport }
import arabic.morphologicalengine.conjugation.model.{ ConjugationInput, NamedTemplate, RootLetters }
import com.alphasystem.arabic.model.JussiveParticle
import com.alphasystem.arabic.morphologicalengine.conjugation.forms.noun.VerbalNoun
import javafx.scene.control.{ Control, Skin }
import scalafx.beans.property.{ BooleanProperty, DoubleProperty, ObjectProperty, StringProperty }
import scalafx.collections.ObservableBuffer

class RootInfoEditorView extends Control {

  private[control] val conjugationInputProperty = ObjectProperty[ConjugationInput](this, "conjugationInput")
  private[control] val rootLettersProperty = ObjectProperty[RootLetters](this, "rootLetters", DefaultRootLetters)
  private[root_info] val familyProperty =
    ObjectProperty[NamedTemplate](this, "family", NamedTemplate.FormICategoryAGroupATemplate)
  private[root_info] val translationProperty = new StringProperty(this, "translation")
  private[root_info] val skipRuleProcessingProperty = new BooleanProperty(this, "skipRuleProcessing", false)
  private[root_info] val removePassiveLineProperty = new BooleanProperty(this, "removePassiveLineProperty", false)
  private[root_info] val jussiveParticleProperty =
    ObjectProperty[Option[JussiveParticle]](this, "jussiveParticle", None)
  private[root_info] val verbalNounsProperty: ObservableBuffer[NounSupport] = ObservableBuffer.empty[NounSupport]

  val labelColumnWidthProperty = new DoubleProperty(this, "labelColumnWidth", -1.0)

  def labelColumnWidth: Double = labelColumnWidthProperty.value
  def labelColumnWidth_=(value: Double): Unit = labelColumnWidthProperty.value = value

  private var synchronizing = false

  setSkin(createDefaultSkin())
  conjugationInputProperty.onChange((_, _, nv) => {
    if Option(nv).isDefined then {
      synchronizing = true
      try {
        rootLetters = nv.rootLetters
        family = nv.namedTemplate
        translation = nv.translation.getOrElse("")
        val conjugationConfiguration = nv.conjugationConfiguration
        skipRuleProcessing = conjugationConfiguration.skipRuleProcessing
        removePassiveLine = conjugationConfiguration.removePassiveLine
        jussiveParticle = conjugationConfiguration.jussiveParticle
        updateVerbalNouns(nv.namedTemplate, nv.verbalNounCodes.flatMap(VerbalNoun.getVerbalNouns))
      } finally synchronizing = false
    }
  })
  verbalNounsProperty.onChange(
    if !synchronizing then syncVerbalNounCodes()
  )
  rootLettersProperty.onChange((_, _, nv) =>
    if Option(nv).isDefined then conjugationInput = conjugationInput.copy(rootLetters = nv)
  )
  familyProperty.onChange((_, _, nv) =>
    if Option(nv).isDefined then conjugationInput = conjugationInput.copy(namedTemplate = nv)
  )
  translationProperty.onChange((_, _, nv) =>
    if Option(nv).isDefined then
      conjugationInput = conjugationInput.copy(translation = Option(nv.trim).filter(_.nonEmpty))
  )
  skipRuleProcessingProperty.onChange((_, _, nv) =>
    if Option(nv).isDefined then
      conjugationInput = conjugationInput.copy(conjugationConfiguration =
        conjugationInput.conjugationConfiguration.copy(skipRuleProcessing = nv)
      )
  )
  removePassiveLineProperty.onChange((_, _, nv) =>
    if Option(nv).isDefined then
      conjugationInput = conjugationInput.copy(conjugationConfiguration =
        conjugationInput.conjugationConfiguration.copy(removePassiveLine = nv)
      )
  )
  jussiveParticleProperty.onChange((_, _, nv) =>
    conjugationInput = conjugationInput.copy(conjugationConfiguration =
      conjugationInput.conjugationConfiguration.copy(jussiveParticle = nv)
    )
  )
  familyProperty.onChange((_, _, nv) => {
    updateVerbalNouns(nv, Seq.empty)
    if !synchronizing then syncVerbalNounCodes()
  })
  reset()

  def conjugationInput: ConjugationInput = conjugationInputProperty.value
  def conjugationInput_=(value: ConjugationInput): Unit = conjugationInputProperty.value = value

  def rootLetters: RootLetters = rootLettersProperty.value
  def rootLetters_=(value: RootLetters): Unit = rootLettersProperty.value = value

  def family: NamedTemplate = familyProperty.value
  private def family_=(value: NamedTemplate): Unit = familyProperty.value = value

  def translation: String = translationProperty.value
  private def translation_=(value: String): Unit = translationProperty.value = Option(value).map(_.trim).getOrElse("")

  private def skipRuleProcessing: Boolean = skipRuleProcessingProperty.value
  private def skipRuleProcessing_=(value: Boolean): Unit = skipRuleProcessingProperty.value = value

  private def removePassiveLine: Boolean = removePassiveLineProperty.value
  private def removePassiveLine_=(value: Boolean): Unit = removePassiveLineProperty.value = value

  def jussiveParticle: Option[JussiveParticle] = jussiveParticleProperty.value
  private[root_info] def jussiveParticle_=(value: Option[JussiveParticle]): Unit = jussiveParticleProperty.value = value

  def verbalNouns: Seq[NounSupport] = verbalNounsProperty.toSeq

  private def updateVerbalNouns(family: NamedTemplate, verbalNouns: Seq[NounSupport]) = {
    val previous = synchronizing
    synchronizing = true
    try {
      verbalNounsProperty.clear()
      var _verbalNouns = verbalNouns
      if _verbalNouns.isEmpty then _verbalNouns = Form.fromNamedTemplate(family).verbalNouns
      verbalNounsProperty.addAll(_verbalNouns)
    } finally synchronizing = previous
  }

  private def syncVerbalNounCodes(): Unit =
    if Option(conjugationInput).isDefined then
      conjugationInput = conjugationInput.copy(verbalNounCodes = verbalNounsProperty.toSeq.map(_.code))

  def reset(): Unit =
    conjugationInput = ConjugationInput(
      namedTemplate = NamedTemplate.FormICategoryAGroupATemplate,
      rootLetters = DefaultRootLetters
    )

  override def createDefaultSkin(): Skin[?] = skin.RootInfoEditorSkin(this)
}

object RootInfoEditorView {
  def apply(): RootInfoEditorView = new RootInfoEditorView()
}
