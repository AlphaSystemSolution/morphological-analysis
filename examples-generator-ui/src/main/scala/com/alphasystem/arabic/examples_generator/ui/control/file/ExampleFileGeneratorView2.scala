package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

import com.alphasystem.arabic.examples_generator.model.ExampleData
import com.alphasystem.arabic.examples_generator.ui.model.{ ExampleRequest, Tag, TagType }
import javafx.scene.control.Skin
import scalafx.beans.property.ObjectProperty
import scalafx.collections.ObservableBuffer

import java.nio.file.Path

class ExampleFileGeneratorView2 extends ActionableControl {

  val exampleRequestProperty: ObjectProperty[Option[ExampleRequest]] =
    new ObjectProperty[Option[ExampleRequest]](this, " exampleRequest")
  private[file] val tagsProperty = new ObservableBuffer[Tag]()

  def exampleRequest: Option[ExampleRequest] = exampleRequestProperty.value
  def exampleRequest_=(value: ExampleRequest): Unit = exampleRequestProperty.value = Option(
    if Option(value).isDefined then value else ExampleRequest(None, ExampleData())
  )

  def filePath: Option[Path] = exampleRequest.flatMap(_.path)

  exampleRequestProperty.onChange((_, _, nv) => {
    val exampleData = nv.map(_.exampleData).getOrElse(ExampleData())
    val singleTableTags = exampleData.examples.getOrElse(Seq.empty).map(_.tag).map(Tag(_, TagType.Single))
    val nestedTableTags = exampleData.nested.getOrElse(Seq.empty).map(_.tag).map(Tag(_, TagType.Nested))
    tagsProperty.setAll(singleTableTags ++ nestedTableTags*)
  })
  setSkin(createDefaultSkin())

  override def createDefaultSkin(): Skin[?] = skin.ExampleFileGeneratorSkin2(this)
}

object ExampleFileGeneratorView2 {
  def apply(): ExampleFileGeneratorView2 = new ExampleFileGeneratorView2()
}
