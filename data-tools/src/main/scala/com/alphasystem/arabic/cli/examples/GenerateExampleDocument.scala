package com.alphasystem
package arabic
package cli
package examples

import arabic.examples_generator.examples.ExampleFileGenerator
import arabic.examples_generator.model.{ SingleTableData, toExampleData }

class GenerateExampleDocument extends BaseCommand("examples") {

  banner("Generate examples document from yml file")

  override def buildDocument(): Unit = {
    toExampleData(srcPath()).examples.map(SingleTableData(_)) match {
      case Some(data) => ExampleFileGenerator.generateDocument(data, destPath())
      case None       => Console.err.println("No examples found in the source file")
    }
  }
}

object GenerateExampleDocument {
  def apply(): GenerateExampleDocument = new GenerateExampleDocument()
}
