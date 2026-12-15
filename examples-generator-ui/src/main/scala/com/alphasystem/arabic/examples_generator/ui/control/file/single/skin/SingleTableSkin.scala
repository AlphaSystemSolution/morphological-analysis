package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package single
package skin

import examples_generator.model.{ TableData, TableProperties }
import control.column.ColumnEditorDialog
import control.table.TablePropertiesEditorDialog
import ui.model.TreeNode
import arabic.fx.ui.util.{ DefaultGap, DefaultInsets, createLabel }
import javafx.scene.control.SkinBase
import scalafx.Includes.*
import scalafx.geometry.Pos
import scalafx.scene.control.{ Label, TitledPane, TreeView }
import scalafx.scene.layout.{ BorderPane, GridPane, Priority, VBox }

private class SingleTableSkin(control: SingleTableView) extends SkinBase[SingleTableView](control) {

  private val columnEditorDialog = ColumnEditorDialog()
  private val tablePropertiesEditorDialog = TablePropertiesEditorDialog(true)

  private val treeView = new TreeView[TreeNode] {
    showRoot = true
    prefWidth = 800
    prefHeight = 600
    vgrow = Priority.Always
    cellFactory = (_: TreeView[TreeNode]) => ExampleFileTreeCell(control)
  }

  control
    .tableDataProperty
    .onChange((_, _, nv) => {
      treeView.root = null
      propertiesGridContainer.children = Seq.empty
      if Option(nv).isDefined then {
        treeView.root = TreeNode.buildTree(nv)
        propertiesGridContainer.children = createPropertiesGrid(nv.tableProperties)
      }
    })

  private val propertiesGridContainer = new VBox {
    spacing = DefaultGap
    padding = DefaultInsets
  }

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

  private def createPropertiesGrid(properties: TableProperties): GridPane = {
    val gridPane = new GridPane {
      hgap = DefaultGap
      vgap = DefaultGap
      alignment = Pos.CenterLeft
    }

    var row = 0
    gridPane.add(createLabel("Tag:"), 0, row)
    gridPane.add(
      new Label {
        text = properties.tag
      },
      1,
      row
    )

    row += 1
    gridPane.add(createLabel("Columns:"), 0, row)
    gridPane.add(
      new Label {
        text = properties.columnString
      },
      1,
      row
    )

    row += 1
    gridPane.add(createLabel("Table Width:"), 0, row)
    gridPane.add(
      new Label {
        text = properties.tableWidth.toString
      },
      1,
      row
    )

    row += 1
    gridPane.add(createLabel("Frame:"), 0, row)
    gridPane.add(
      new Label {
        text = properties.frame.toString
      },
      1,
      row
    )

    row += 1
    gridPane.add(createLabel("Grid:"), 0, row)
    gridPane.add(
      new Label {
        text = properties.grid.toString
      },
      1,
      row
    )

    row += 1
    gridPane.add(createLabel("Role:"), 0, row)
    gridPane.add(
      new Label {
        text = properties.role.getOrElse("None")
      },
      1,
      row
    )

    gridPane
  }
}

object SingleTableSkin {
  private[single] def apply(control: SingleTableView): SingleTableSkin = new SingleTableSkin(control)
}
