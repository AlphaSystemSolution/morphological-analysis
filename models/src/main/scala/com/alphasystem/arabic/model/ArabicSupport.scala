package com.alphasystem
package arabic
package model

trait ArabicSupport {

  def index = 0
  lazy val displayName: String = {
    var name = getClass.getSimpleName
    name = if Option(name).isEmpty then "$" else name
    name = name.replace("$", "").trim
    name
  }
  def label: String
}

object ArabicSupport {
  given ordering: Ordering[ArabicSupport] = (x: ArabicSupport, y: ArabicSupport) => x.index.compareTo(y.index)
}
