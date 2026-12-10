package com.alphasystem
package arabic
package examples_generator
package model

import examples_generator.morphologicalchart.Conjugations
import io.circe.syntax.*
import io.circe.{ Decoder, Encoder, Json }

import java.nio.file.Path
import scala.util.Try

enum DataFileKind {
  case Example, Conjugations
}

object DataFileKind {
  given Encoder[DataFileKind] = Encoder.encodeString.contramap(_.toString)

  given Decoder[DataFileKind] =
    Decoder
      .decodeString
      .emap(value =>
        Try(DataFileKind.valueOf(value))
          .toEither
          .left
          .map(_ => s"Unknown fileType: $value")
      )
}

enum DataFile {
  case ExampleFile(data: SingleTableData)
  case ConjugationsFile(data: Conjugations)
}

private val FileTypeKey = "fileType"

private val KindToKeys: Map[DataFileKind, Set[String]] = Map(
  DataFileKind.Example -> Set("examples"),
  DataFileKind.Conjugations -> Set("single", "paired", "full")
)

def readDataFile(path: Path): DataFile = {
  val json = fromFile[Json](path)
  val obj = json.asObject.getOrElse(throw new IllegalArgumentException(s"$path is not a YAML object"))
  val kind = obj(FileTypeKey) match {
    case Some(value) =>
      value.as[DataFileKind] match {
        case Right(kind) => kind
        case Left(ex)    => throw ex
      }
    case None =>
      KindToKeys.collectFirst { case (kind, keys) if keys.exists(obj.contains) => kind } match {
        case Some(kind) => kind
        case None       => throw new IllegalArgumentException(s"Unable to determine file type for $path")
      }
  }
  kind match {
    case DataFileKind.Example      => DataFile.ExampleFile(toExampleData(json))
    case DataFileKind.Conjugations => DataFile.ConjugationsFile(morphologicalchart.toConjugations(json))
  }
}

def toDataFileYaml(kind: DataFileKind, json: Json): String =
  toYaml(Json.obj(FileTypeKey -> kind.asJson).deepMerge(json))
