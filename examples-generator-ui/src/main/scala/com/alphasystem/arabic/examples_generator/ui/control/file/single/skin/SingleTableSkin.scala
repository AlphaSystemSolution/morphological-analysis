package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package single
package skin

import examples_generator.model.{ ColumnData, TableData, TableProperties }
import control.column.ColumnEditorDialog
import control.table.TablePropertiesEditorDialog
import ui.model.{ Action, TreeNode }
import arabic.fx.ui.util.{ DefaultGap, DefaultInsets, createLabel }
import javafx.scene.control.SkinBase
import scalafx.Includes.*
import scalafx.geometry.Pos
import scalafx.scene.control.Alert.AlertType
import scalafx.scene.control.{ Alert, Label, TitledPane, TreeView }
import scalafx.scene.layout.{ BorderPane, GridPane, Priority, VBox }

import java.util.UUID
import scala.jdk.CollectionConverters.*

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

  treeView
    .getSelectionModel
    .selectedItemProperty()
    .onChange { (_, _, newItem) =>
      Option(newItem).map(_.getValue) match {
        case Some(TreeNode.TableNode(tableData)) =>
          control.clearRowSelection()
          control.clearColumnSelection()
          control.action = Action.SelectTable(tableData.tableProperties)
        case Some(TreeNode.RowNode(row, _)) =>
          selectOwningRow(newItem)
          control.clearColumnSelection()
        case Some(TreeNode.ColumnNode(columnData, _)) =>
          selectOwningRow(newItem)
          control.selectColumn(columnData)
        case Some(TreeNode.ColumnPropertiesNode(columnData)) =>
          selectOwningRow(newItem)
          control.selectColumn(columnData)
        case _ =>
          control.clearRowSelection()
          control.clearColumnSelection()
      }
    }

  control
    .actionProperty
    .onChange((_, _, nv) => {
      nv match {
        case Action.SelectColumn(columnData)     => editColumn(columnData)
        case Action.SelectTable(tableProperties) => editTable(tableProperties)
        case _                                   => // mutations are handled by SingleTableView
      }
    })

  control
    .tableDataProperty
    .onChange((_, _, nv) => {
      // capture selection before rebuilding the tree, since resetting the root
      // clears the tree selection which clears the control's selection properties
      val selectedRowId = Option(control.selectedRowProperty.value).map(_.id)
      val selectedColumnId = Option(control.selectedColumnProperty.value).map(_.id)
      val expanded = expandedKeys(treeView.getRoot)
      treeView.root = null
      propertiesGridContainer.children = Seq.empty
      if Option(nv).isDefined then {
        treeView.root = TreeNode.buildTree(nv)
        propertiesGridContainer.children = createPropertiesGrid(nv.tableProperties)
        restoreExpansion(treeView.getRoot, expanded)
        treeView.getSelectionModel.clearSelection()
        restoreSelection(selectedRowId, selectedColumnId)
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

  private def restoreSelection(selectedRowId: Option[UUID], selectedColumnId: Option[UUID]): Unit =
    Option(treeView.getRoot).foreach { root =>
      val selectedItem =
        (selectedRowId, selectedColumnId) match {
          case (Some(rowId), Some(columnId)) =>
            root
              .getChildren
              .asScala
              .find(rowItem => valueId(rowItem).contains(rowId))
              .flatMap(_.getChildren.asScala.find(columnItem => valueId(columnItem).contains(columnId)))
          case (Some(rowId), None) =>
            root.getChildren.asScala.find(rowItem => valueId(rowItem).contains(rowId))
          case _ => None
        }
      selectedItem.foreach(treeView.getSelectionModel.select(_))
    }

  private def expandedKeys(root: javafx.scene.control.TreeItem[TreeNode]): Set[(String, UUID)] = {
    def walk(item: javafx.scene.control.TreeItem[TreeNode]): Set[(String, UUID)] =
      item.getChildren.asScala.toSet.flatMap(walk) ++
        (if item.isExpanded then nodeKey(item).toSet else Set.empty)
    Option(root).toSet.flatMap(walk)
  }

  private def restoreExpansion(
    root: javafx.scene.control.TreeItem[TreeNode],
    keys: Set[(String, UUID)]
  ): Unit = {
    def walk(item: javafx.scene.control.TreeItem[TreeNode]): Unit = {
      if nodeKey(item).exists(keys.contains) then item.setExpanded(true)
      item.getChildren.asScala.foreach(walk)
    }
    Option(root).foreach(walk)
  }

  private def nodeKey(item: javafx.scene.control.TreeItem[TreeNode]): Option[(String, UUID)] =
    Option(item).map(_.getValue).flatMap {
      case TreeNode.NestedTableNode(data)   => Some("nested" -> data.id)
      case TreeNode.TableNode(data)         => Some("table" -> data.id)
      case TreeNode.RowNode(row, _)         => Some("row" -> row.id)
      case TreeNode.ColumnNode(column, _)   => Some("column" -> column.id)
      case TreeNode.ColumnPropertiesNode(c) => Some("column-properties" -> c.id)
    }

  private def valueId(item: javafx.scene.control.TreeItem[TreeNode]): Option[UUID] =
    Option(item).map(_.getValue).flatMap {
      case TreeNode.RowNode(row, _)       => Some(row.id)
      case TreeNode.ColumnNode(column, _) => Some(column.id)
      case _                              => None
    }

  private def editColumn(columnData: ColumnData): Unit = {
    columnEditorDialog.setColumnData(columnData)
    columnEditorDialog.showAndWait() match {
      case Some(Some(columnData: ColumnData)) =>
        control.action = Action.UpdateColumn(columnData)
      case _ => // do nothing
    }
  }

  private def editTable(tableProperties: TableProperties): Unit = {
    tablePropertiesEditorDialog.setTableProperties(tableProperties)
    tablePropertiesEditorDialog.showAndWait() match {
      case Some(Some(tableProperties: TableProperties)) =>
        if tableProperties.tag != control.tableData.tableProperties.tag && control
            .existingTags()
            .contains(tableProperties.tag)
        then
          new Alert(AlertType.Error) {
            title = "Duplicate Tag"
            headerText = s"""Tag "${tableProperties.tag}" already exists."""
          }.showAndWait()
        else control.action = Action.UpdateTable(tableProperties)
      case _ => // do nothing
    }
  }

  private def selectOwningRow(item: javafx.scene.control.TreeItem[TreeNode]): Unit = {
    var current = item
    while current != null && !current.getValue.isInstanceOf[TreeNode.RowNode] do current = current.getParent
    if current != null then {
      val rowId = current.getValue.asInstanceOf[TreeNode.RowNode].rowData.id
      Option(control.tableData).toSeq.flatMap(_.row).find(_.id == rowId).foreach(control.selectRow)
    }
  }

  private def createPropertiesGrid(properties: TableProperties): GridPane = {
    val gridPane = new GridPane {
      hgap = DefaultGap
      vgap = DefaultGap
      alignment = Pos.CenterLeft
    }

    var row = 0
    gridPane.add(createLabel("Tag:"), 0, row)
    gridPane.add(new Label(properties.tag), 1, row)

    row += 1
    gridPane.add(createLabel("Columns:"), 0, row)
    gridPane.add(new Label(properties.columnString), 1, row)

    row += 1
    gridPane.add(createLabel("Table Width:"), 0, row)
    gridPane.add(new Label(properties.tableWidth.toString), 1, row)

    row += 1
    gridPane.add(createLabel("Frame:"), 0, row)
    gridPane.add(new Label(properties.frame.toString), 1, row)

    row += 1
    gridPane.add(createLabel("Grid:"), 0, row)
    gridPane.add(new Label(properties.grid.toString), 1, row)

    row += 1
    gridPane.add(createLabel("Role:"), 0, row)
    gridPane.add(new Label(properties.role.getOrElse("None")), 1, row)

    row += 1
    gridPane.add(createLabel("Unbreakable table:"), 0, row)
    gridPane.add(new Label(properties.unbreakable.getOrElse(false).toString), 1, row)

    gridPane
  }
}

object SingleTableSkin {
  private[single] def apply(control: SingleTableView): SingleTableSkin = new SingleTableSkin(control)
}
