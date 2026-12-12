package com.alphasystem
package arabic
package examples_generator
package ui
package control
package file

case class Tag(name: String, tagType: TagType) {
  override def toString: String = name
}

enum TagType {
  case Single, Nested
}
