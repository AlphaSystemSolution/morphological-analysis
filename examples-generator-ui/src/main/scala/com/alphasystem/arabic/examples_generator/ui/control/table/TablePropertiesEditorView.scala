package com.alphasystem
package arabic
package examples_generator
package ui
package control
package table

import examples_generator.model.{
  Frame,
  Grid,
  HorizontalAlignment,
  TableColumnInfo,
  TableProperties,
  VerticalAlignment
}
import javafx.scene.control.{ Control, Skin }
import scalafx.beans.binding.{ Bindings, BooleanBinding }
import scalafx.beans.property.{
  BooleanProperty,
  IntegerProperty,
  ObjectProperty,
  ReadOnlyBooleanProperty,
  ReadOnlyBooleanWrapper,
  StringProperty
}
import scalafx.collections.ObservableBuffer

import scala.util.Try

class TablePropertiesEditorView(val singleTableType: Boolean) extends Control {

  private[table] val tagProperty = StringProperty("")
  private[table] val tableWidthProperty = StringProperty("100")
  private[table] val numOfInnerTablesProperty = StringProperty("")
  private[table] val frameProperty = ObjectProperty[Frame](this, "frame")
  private[table] val gridProperty = ObjectProperty[Grid](this, "grid")
  private[table] val roleProperty = StringProperty("")
  private[table] val unbreakableProperty = BooleanProperty(false)
  private[table] val columnWidthProperty = StringProperty("")
  private[table] val horizontalAlignmentProperty = ObjectProperty[HorizontalAlignment](this, "horizontalAlignment")
  private[table] val verticalAlignmentProperty = ObjectProperty[VerticalAlignment](this, "verticalAlignment")
  private[table] val columnInfosProperty = ObservableBuffer[TableColumnInfo]()
  private val enableWrapperProperty = new ReadOnlyBooleanWrapper(this, "enable")

  setSkin(createDefaultSkin())
  reset()
  initEnableProperty

  def tag: String = tagProperty.value
  private[table] def tag_=(value: String): Unit = tagProperty.value = value

  def tableWidth: String = tableWidthProperty.value
  private[table] def tableWidth_=(value: String): Unit = tableWidthProperty.value = value

  private def numOfInnerTables: String = numOfInnerTablesProperty.value
  private[table] def numOfInnerTables_=(value: String): Unit = numOfInnerTablesProperty.value = value

  def frame: Frame = frameProperty.value
  private[table] def frame_=(value: Frame): Unit = frameProperty.value = value

  def grid: Grid = gridProperty.value
  private[table] def grid_=(value: Grid): Unit = gridProperty.value = value

  def role: String = roleProperty.value
  private[table] def role_=(value: String): Unit = roleProperty.value = value

  def unbreakable: Boolean = unbreakableProperty.value
  private[table] def unbreakable_=(value: Boolean): Unit = unbreakableProperty.value = value

  def columnWidth: String = columnWidthProperty.value
  private[table] def columnWidth_=(value: String): Unit = columnWidthProperty.value = value

  def horizontalAlignment: HorizontalAlignment = horizontalAlignmentProperty.value
  private[table] def horizontalAlignment_=(value: HorizontalAlignment): Unit = horizontalAlignmentProperty.value = value

  def verticalAlignment: VerticalAlignment = verticalAlignmentProperty.value
  private[table] def verticalAlignment_=(value: VerticalAlignment): Unit = verticalAlignmentProperty.value = value

  def enableProperty: ReadOnlyBooleanProperty = enableWrapperProperty.readOnlyProperty
  def enable: Boolean = enableWrapperProperty.value

  private def columnInfos: Seq[TableColumnInfo] = columnInfosProperty.toSeq

  def tableProperties: TableProperties =
    TableProperties(
      tag = tag,
      columns = columnInfos,
      tableWidth = Try(tableWidth.toInt).getOrElse(100),
      frame = frame,
      grid = grid,
      role = if role.isEmpty then None else Some(role),
      numOfInnerTables = Try(numOfInnerTables.toInt).toOption,
      unbreakable = if unbreakable then Some(true) else None
    )

  def tableProperties_=(value: TableProperties): Unit = {
    reset()
    tag = value.tag
    tableWidth = value.tableWidth.toString
    numOfInnerTables = value.numOfInnerTables.getOrElse(0).toString
    frame = value.frame
    grid = value.grid
    role = value.role.getOrElse("")
    unbreakable = value.unbreakable.getOrElse(false)
    columnInfosProperty.addAll(value.columns)
  }

  def reset(): Unit = {
    tag = ""
    tableWidth = "100"
    numOfInnerTables = ""
    frame = Frame.All
    grid = Grid.All
    role = ""
    unbreakable = false
    horizontalAlignment = HorizontalAlignment.Center
    verticalAlignment = VerticalAlignment.Center
    columnInfosProperty.clear()
  }

  private lazy val initEnableProperty: Unit = {
    val tableTypeProperty = Bindings.createBooleanBinding(() => singleTableType)
    val columnInfoBinding = Bindings.createBooleanBinding(() => columnInfosProperty.nonEmpty, columnInfosProperty)
    val singleTableBinding = tagProperty.isNotEmpty.and(tableTypeProperty).and(columnInfoBinding)
    val nestedTableBinding =
      tagProperty
        .isNotEmpty
        .and(tableTypeProperty.not())
        .and(numOfInnerTablesProperty.isNotEmpty)
        .and(columnInfoBinding)
    enableWrapperProperty.bind(singleTableBinding.or(nestedTableBinding))
  }

  override def createDefaultSkin(): Skin[?] = skin.TablePropertiesEditorSkin(this)
}

object TablePropertiesEditorView {
  def apply(singleTableType: Boolean): TablePropertiesEditorView = new TablePropertiesEditorView(singleTableType)
}
