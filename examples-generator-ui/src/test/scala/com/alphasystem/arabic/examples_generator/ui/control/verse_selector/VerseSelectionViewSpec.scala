package com.alphasystem
package arabic
package examples_generator
package ui
package control
package verse_selector

import examples_generator.model.VerseSearchResult
import ui.utils.ConjugationsSpec
import javafx.application.Platform
import munit.FunSuite

import java.util.concurrent.{ FutureTask, TimeUnit }

class VerseSelectionViewSpec extends FunSuite {

  private def onFx[A](body: => A): A = {
    ConjugationsSpec.initialize()
    val task = new FutureTask[A](() => body)
    Platform.runLater(task)
    task.get(20, TimeUnit.SECONDS)
  }

  test("setInitialSelection restores appendChapterReference after reset") {
    val result = onFx {
      val view = VerseSelectionView()
      view.reset()
      view.setInitialSelection(VerseSearchResult(1, "الفاتحة", 1, 1, 1, 2, "text", appendChapterReference = false))
      view.appendChapterReference
    }
    assertEquals(result, false)
  }
}
