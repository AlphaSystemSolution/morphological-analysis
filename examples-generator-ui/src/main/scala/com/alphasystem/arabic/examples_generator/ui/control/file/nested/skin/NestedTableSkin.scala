package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file
package nested
package skin

import examples_generator.model.{ ColumnData, NestedTableData, TableProperties }
import control.column.ColumnEditorDialog
import control.table.{ NestedTablePropertiesEditorDialog, TablePropertiesEditorDialog }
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

private class NestedTableSkin(control: NestedTableView) extends SkinBase[NestedTableView](control) {

  private val columnEditorDialog = ColumnEditorDialog()
  private val tablePropertiesEditorDialog = TablePropertiesEditorDialog(false)
  private lazy val nestedTablePropertiesEditorDialog = NestedTablePropertiesEditorDialog()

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
        case Some(TreeNode.NestedTableNode(_)) =>
          control.selectInnerTable(null)
          control.clearRowSelection()
          control.clearColumnSelection()
        case Some(TreeNode.TableNode(tableData)) =>
          control.selectInnerTable(tableData)
          control.clearRowSelection()
          control.clearColumnSelection()
          control.action = Action.SelectTable(tableData.tableProperties)
        case Some(TreeNode.RowNode(_, _)) =>
          selectOwningNodes(newItem)
          control.clearColumnSelection()
        case Some(TreeNode.ColumnNode(columnData, _)) =>
          selectOwningNodes(newItem)
          control.selectColumn(columnData)
        case Some(TreeNode.ColumnPropertiesNode(columnData)) =>
          selectOwningNodes(newItem)
          control.selectColumn(columnData)
        case _ =>
          control.selectInnerTable(null)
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
        case Action.SelectNestedTable(data)      => editNestedTable(data)
        case _                                   => // mutations are handled by NestedTableView
      }
    })

  private val propertiesGridContainer = new VBox {
    spacing = DefaultGap
    padding = DefaultInsets
  }

  control
    .nestedTableProperty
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
        propertiesGridContainer.children = createPropertiesGrid(nv.tag, nv.tables.length, nv.unbreakable)
        restoreExpansion(treeView.getRoot, expanded)
        treeView.getSelectionModel.clearSelection()
        restoreSelection(selectedRowId, selectedColumnId)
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

  private def restoreSelection(selectedRowId: Option[UUID], selectedColumnId: Option[UUID]): Unit =
    Option(treeView.getRoot).foreach { root =>
      val rowItem =
        selectedRowId.flatMap(rowId =>
          root
            .getChildren
            .asScala
            .flatMap(_.getChildren.asScala)
            .find(item => valueId(item).contains(rowId))
        )
      val selectedItem =
        (rowItem, selectedColumnId) match {
          case (Some(row), Some(columnId)) =>
            row.getChildren.asScala.find(item => valueId(item).contains(columnId)).orElse(rowItem)
          case _ => rowItem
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

  private def selectOwningNodes(item: javafx.scene.control.TreeItem[TreeNode]): Unit = {
    var current = item
    var rowItem: javafx.scene.control.TreeItem[TreeNode] = null
    var tableItem: javafx.scene.control.TreeItem[TreeNode] = null
    while current != null do {
      current.getValue match {
        case _: TreeNode.RowNode   => if rowItem == null then rowItem = current
        case _: TreeNode.TableNode => if tableItem == null then tableItem = current
        case _                     => // do nothing
      }
      current = current.getParent
    }
    Option(tableItem).map(_.getValue).foreach {
      case TreeNode.TableNode(tableData) =>
        control.selectInnerTable(tableData)
        Option(rowItem).map(_.getValue).foreach {
          case TreeNode.RowNode(rowData, _) =>
            tableData.row.find(_.id == rowData.id).foreach(control.selectRow)
          case _ => // do nothing
        }
      case _ => // do nothing
    }
  }

  private def editColumn(columnData: ColumnData): Unit = {
    columnEditorDialog.setColumnData(columnData)
    columnEditorDialog.showAndWait() match {
      case Some(Some(columnData: ColumnData)) =>
        control.action = Action.UpdateColumn(columnData)
      case _ => // do nothing
    }
  }

  private def editNestedTable(data: NestedTableData): Unit = {
    nestedTablePropertiesEditorDialog.setNestedTable(data)
    nestedTablePropertiesEditorDialog.showAndWait() match {
      case Some(Some((tag: String, unbreakable: Boolean))) =>
        if tag != data.tag && control.existingTags().contains(tag) then
          new Alert(AlertType.Error) {
            title = "Duplicate Tag"
            headerText = s"""Tag "$tag" already exists."""
          }.showAndWait()
        else control.action = Action.UpdateNestedTable(tag, unbreakable)
      case _ => // do nothing
    }
  }

  private def editTable(tableProperties: TableProperties): Unit = {
    tablePropertiesEditorDialog.setTableProperties(tableProperties)
    tablePropertiesEditorDialog.showAndWait() match {
      case Some(Some(tableProperties: TableProperties)) =>
        control.action = Action.UpdateTable(tableProperties)
      case _ => // do nothing
    }
  }

  private def createPropertiesGrid(tag: String, numOfNesedTables: Int, unbreakable: Boolean): GridPane = {
    val gridPane = new GridPane {
      hgap = DefaultGap
      vgap = DefaultGap
      alignment = Pos.CenterLeft
    }

    var row = 0
    gridPane.add(createLabel("Tag:"), 0, row)
    gridPane.add(new Label(tag), 1, row)

    row += 1
    gridPane.add(createLabel("Number of nested tables:"), 0, row)
    gridPane.add(new Label(numOfNesedTables.toString), 1, row)

    row += 1
    gridPane.add(createLabel("Unbreakable table:"), 0, row)
    gridPane.add(new Label(unbreakable.toString), 1, row)

    gridPane
  }
}

object NestedTableSkin {
  private[nested] def apply(control: NestedTableView): NestedTableSkin = new NestedTableSkin(control)
}
