package com.alphasystem
package arabic
package utils

import org.jdom2.Document
import org.jdom2.input.SAXBuilder

enum ScriptType(val fileName: String) extends Enum[ScriptType] {

  case Simple extends ScriptType("quran-simple.xml")
  case Uthmani extends ScriptType("quran-uthmani.xml")

  lazy val getDocument: Document = (new SAXBuilder).build(fileName.asResourceUrl)
}
