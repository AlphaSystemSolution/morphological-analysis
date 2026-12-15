package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

import com.alphasystem.arabic.examples_generator.ui.model.Tag
import examples_generator.model.{ ExampleData, TableColumnInfo, TableData, TableProperties }
import ui.utils.ConjugationsSpec
import javafx.application.Platform
import javafx.scene.{ Node, Parent }
import javafx.scene.control.{ ComboBox, TreeView }
import munit.FunSuite

import java.util.UUID
import java.util.concurrent.{ FutureTask, TimeUnit }
import scala.jdk.CollectionConverters.*

class ExampleFileGeneratorViewOldSpec extends FunSuite {

  private def onFx[A](body: => A): A = {
    ConjugationsSpec.initialize()
    val task = new FutureTask[A](() => body)
    Platform.runLater(task)
    task.get(20, TimeUnit.SECONDS)
  }

  private def descendants(node: Node): Seq[Node] =
    node +: (node match {
      case p: Parent => p.getChildrenUnmodifiable.asScala.toSeq.flatMap(descendants)
      case _         => Seq.empty
    })

  private def table(tag: String) =
    TableData(UUID.randomUUID(), TableProperties(tag, Seq(TableColumnInfo(id = UUID.randomUUID(), width = 100))))

  test("first table is selected and rendered when example data is added") {
    onFx {
      val view = ExampleFileGeneratorViewOld()
      view.addExampleData(ExampleData(examples = Some(Seq(table("a"), table("b")))))
      val nodes = descendants(view)
      val combo = nodes.collectFirst { case c: ComboBox[?] => c.asInstanceOf[ComboBox[Tag]] }.get
      val tree = nodes.collectFirst { case t: TreeView[?] => t }.get
      assertEquals(combo.getItems.asScala.map(_.name).toSeq, Seq("a", "b"))
      assertEquals(Option(combo.getSelectionModel.getSelectedItem).map(_.name), Some("a"))
      assert(tree.getRoot != null)
    }
  }

  test("selection and tree survive setting the file path") {
    onFx {
      val view = ExampleFileGeneratorViewOld()
      view.addExampleData(ExampleData(examples = Some(Seq(table("a"), table("b")))))
      view.filePath = java.nio.file.Paths.get("x.adoc")
      val nodes = descendants(view)
      val combo = nodes.collectFirst { case c: ComboBox[?] => c.asInstanceOf[ComboBox[Tag]] }.get
      val tree = nodes.collectFirst { case t: TreeView[?] => t }.get
      assertEquals(Option(combo.getSelectionModel.getSelectedItem).map(_.name), Some("a"))
      assert(tree.getRoot != null)
    }
  }
}
