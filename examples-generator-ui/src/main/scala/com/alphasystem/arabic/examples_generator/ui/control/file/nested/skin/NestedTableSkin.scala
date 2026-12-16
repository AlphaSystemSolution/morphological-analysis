package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package nested
package skin

import com.alphasystem.arabic.examples_generator.model.TableProperties
import com.alphasystem.arabic.examples_generator.ui.control.column.ColumnEditorDialog
import com.alphasystem.arabic.examples_generator.ui.control.table.TablePropertiesEditorDialog
import com.alphasystem.arabic.examples_generator.ui.model.TreeNode
import com.alphasystem.arabic.fx.ui.util.{ DefaultGap, DefaultInsets, createLabel }
import javafx.scene.control.SkinBase
import scalafx.geometry.Pos
import scalafx.scene.control.{ Label, TitledPane, TreeView }
import scalafx.scene.layout.{ BorderPane, GridPane, Priority, VBox }

private class NestedTableSkin(control: NestedTableView) extends SkinBase[NestedTableView](control) {

  private val columnEditorDialog = ColumnEditorDialog()
  private val tablePropertiesEditorDialog = TablePropertiesEditorDialog(false)

  private val treeView = new TreeView[TreeNode] {
    showRoot = true
    prefWidth = 800
    prefHeight = 600
    vgrow = Priority.Always
    cellFactory = (_: TreeView[TreeNode]) => ExampleFileTreeCell(control)
  }

  private val propertiesGridContainer = new VBox {
    spacing = DefaultGap
    padding = DefaultInsets
  }

  control
    .nestedTableProperty
    .onChange((_, _, nv) => {
      treeView.root = null
      propertiesGridContainer.children = Seq.empty
      if Option(nv).isDefined then {
        treeView.root = TreeNode.buildTree(nv)
        propertiesGridContainer.children = createPropertiesGrid(nv.tag, nv.unbreakable.getOrElse(false))
      }
    })

  private val mainPanel = new BorderPane {
    center = new VBox {
      spacing = DefaultGap
      padding = DefaultInsets
      children = Seq(
        new TitledPane {
          text = "Table Properties"
          content = propertiesGridContainer
          expanded = false
        },
        treeView
      )
    }
  }

  getChildren.add(mainPanel)

  private def createPropertiesGrid(tag: String, unbreakable: Boolean): GridPane = {
    val gridPane = new GridPane {
      hgap = DefaultGap
      vgap = DefaultGap
      alignment = Pos.CenterLeft
    }

    var row = 0
    gridPane.add(createLabel("Tag:"), 0, row)
    gridPane.add(new Label(tag), 1, row)

    row += 1
    gridPane.add(createLabel("Unbreakable table:"), 0, row)
    gridPane.add(new Label(unbreakable.toString), 1, row)

    gridPane
  }
}

object NestedTableSkin {
  private[nested] def apply(control: NestedTableView): NestedTableSkin = new NestedTableSkin(control)
}
