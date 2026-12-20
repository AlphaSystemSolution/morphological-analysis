package com.alphasystem
package arabic
package examples_generator
package ui
package model

case class Tag(name: String, tagType: TagType)

enum TagType {
  case Single, Nested
}
