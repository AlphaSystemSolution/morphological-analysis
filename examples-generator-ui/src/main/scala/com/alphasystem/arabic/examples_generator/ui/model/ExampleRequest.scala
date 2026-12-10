package com.alphasystem
package arabic
package examples_generator
package ui
package model

import examples_generator.model.SingleTableData

import java.nio.file.Path

case class ExampleRequest(path: Option[Path], singleTableData: SingleTableData, newFileSaved: Boolean = false)
