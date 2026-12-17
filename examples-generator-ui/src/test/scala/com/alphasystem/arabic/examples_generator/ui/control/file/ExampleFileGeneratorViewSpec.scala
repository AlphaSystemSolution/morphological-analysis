package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

import com.alphasystem.arabic.examples_generator.ui.model.{ Action, ExampleRequest, InsertPosition, Tag }
import examples_generator.model.{ ExampleData, NestedTableData, TableColumnInfo, TableData, TableProperties }
import ui.utils.ConjugationsSpec
import javafx.application.Platform
import javafx.scene.{ Node, Parent }
import javafx.scene.control.{ ComboBox, TreeView }
import munit.FunSuite

import java.util.UUID
import java.util.concurrent.{ FutureTask, TimeUnit }
import scala.jdk.CollectionConverters.*

class ExampleFileGeneratorViewSpec extends FunSuite {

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

  test("combobox is present and populated when example data is added") {
    onFx {
      val view = ExampleFileGeneratorView()
      view.exampleRequest = ExampleRequest(None, ExampleData(examples = Some(Seq(table("a"), table("b")))))
      val nodes = descendants(view)
      println(s"==== total nodes: ${nodes.size}")
      nodes.foreach(n => println(s"  node: ${n.getClass.getName}"))
      val combo = nodes.collectFirst { case c: ComboBox[?] => c.asInstanceOf[ComboBox[Tag]] }
      assert(combo.isDefined, "combobox not found in scene graph")
      println(s"==== combo items: ${combo.get.getItems.asScala.map(_.name).mkString(",")}")
      println(s"==== selected: ${Option(combo.get.getSelectionModel.getSelectedItem).map(_.name)}")
      assertEquals(combo.get.getItems.asScala.map(_.name).toSeq, Seq("a", "b"))
      assertEquals(Option(combo.get.getSelectionModel.getSelectedItem).map(_.name), Some("a"))
    }
  }

  test("AddRow action is routed to the single table view, persists the row, and marks dirty") {
    onFx {
      val view = ExampleFileGeneratorView()
      view.exampleRequest = ExampleRequest(None, ExampleData(examples = Some(Seq(table("a")))))
      view.markClean()
      val rowsBefore = view.exampleRequest.get.exampleData.examples.get.head.row.size
      view.action = Action.AddRow(InsertPosition.After)
      val rowsAfter = view.exampleRequest.get.exampleData.examples.get.head.row.size
      assertEquals(rowsAfter, rowsBefore + 1)
      assert(view.dirty)
    }
  }

  test("addNestedTableData appends to nested data, selects it, and renders the nested table view") {
    onFx {
      val view = ExampleFileGeneratorView()
      view.exampleRequest = ExampleRequest(None, ExampleData(examples = Some(Seq(table("a")))))
      view.markClean()
      val nestedTableData =
        NestedTableData(UUID.randomUUID(), "nested", false, Seq(table("n1"), table("n2")))
      view.addNestedTableData(nestedTableData)
      view.selectNestedTable("nested")
      assertEquals(view.exampleRequest.get.exampleData.nested.get.toSeq, Seq(nestedTableData))
      assert(view.dirty)
      assertEquals(view.selectedNestedTableProperty.value, nestedTableData)
      val nodes = descendants(view)
      assert(
        nodes.exists(_.isInstanceOf[TreeView[?]]),
        "nested table TreeView not found in scene graph"
      )
    }
  }

  test("AddRow on a nested table appends a row to every inner table and marks dirty") {
    onFx {
      val view = ExampleFileGeneratorView()
      val nestedTableData =
        NestedTableData(UUID.randomUUID(), "nested", false, Seq(table("n1"), table("n2")))
      view.exampleRequest = ExampleRequest(None, ExampleData(nested = Some(Seq(nestedTableData))))
      view.markClean()
      view.action = Action.AddRow(InsertPosition.After)
      val tablesAfter = view.exampleRequest.get.exampleData.nested.get.head.tables
      assertEquals(tablesAfter.map(_.row.size), Seq(1, 1))
      assert(view.dirty)
    }
  }
}
