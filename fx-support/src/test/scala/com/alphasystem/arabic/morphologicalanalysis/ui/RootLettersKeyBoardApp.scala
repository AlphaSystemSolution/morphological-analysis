package com.alphasystem
package arabic
package morphologicalanalysis
package ui

import arabic.fx.ui.util.UIUserPreferences
import com.alphasystem.arabic.morphologicalanalysis.ui.control.keyboard.ArabicKeyBoardView
import morphologicalengine.conjugation.model.RootLetters
import scalafx.Includes.*
import scalafx.application.JFXApp3
import scalafx.geometry.{ Insets, NodeOrientation }
import scalafx.scene.control.TextArea
import scalafx.scene.layout.{ Priority, VBox }
import scalafx.scene.{ Node, Scene }
import scalafx.stage.Screen

object RootLettersKeyBoardApp extends JFXApp3 {

  private class TestPreferences extends UIUserPreferences(classOf[TestPreferences]) {
    override protected val nodePrefix: String = "fx-support-test"
  }

  private given UIUserPreferences = new TestPreferences()

  override def start(): Unit = {
    val keyBoardView = ArabicKeyBoardView()

    val textArea = new TextArea() {
      editable = false
      prefRowCount = 4
      font = fonts()
      // text = toText(keyBoardView.rootLetters)
      nodeOrientation = NodeOrientation.RightToLeft
    }

    keyBoardView
      .selectedLabelProperty
      .onChange((_, _, nv) =>
        nv.foreach { v =>
          textArea.text = textArea.text.value + v.unicode
        }
      )
    // keyBoardView.rootLettersProperty.onChange((_, _, nv) => textArea.text = toText(nv))

    stage = new JFXApp3.PrimaryStage {
      title = "Root Letters Keyboard"
      scene = new Scene {
        content = new VBox(10) {
          padding = Insets(10)
          children = Seq[Node](keyBoardView, textArea)
          VBox.setVgrow(textArea, Priority.Always)
        }
      }
    }

    val bounds = Screen.primary.visualBounds
    stage.x = bounds.minX
    stage.y = bounds.minY
    stage.width = bounds.width
    stage.height = bounds.height
    stage.resizable = true
  }

  private def toText(rootLetters: RootLetters): String = rootLetters.rawString

  private def fonts()(using p: UIUserPreferences) = p.arabicFont(30)
}
