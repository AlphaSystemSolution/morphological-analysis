package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

import com.alphasystem.arabic.examples_generator.ui.model.Action
import javafx.scene.control.Control
import scalafx.beans.property.ObjectProperty

trait ActionableControl extends Control {

  val actionProperty: ObjectProperty[Action] = ObjectProperty[Action](this, "action")
  
  def action: Action = actionProperty.value
  def action_=(value: Action): Unit = actionProperty.value = value
}
