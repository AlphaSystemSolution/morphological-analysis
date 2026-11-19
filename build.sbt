import Dependencies.*

def configureBuildInfo(project: Project) = project
  .enablePlugins(BuildInfoPlugin)
  .settings(
    buildInfoPackage := s"${organization.value}.${normalizedName.value.replace('-', '_')}",
    buildInfoKeys := Seq[BuildInfoKey](
      name,
      normalizedName,
      description,
      homepage,
      startYear,
      organization,
      organizationName,
      version,
      scalaVersion,
      sbtVersion,
      BuildInfoKey(Compile / allDependencies)
    )
  )

def commonSettings(project: Project): Project = project
  .settings(
    organization := "com.alphasystem.arabic",
    version := "0.1.0-SNAPSHOT",
    scalaVersion := Versions.scala3,
    // crossScalaVersions := Seq(V.Scala3, V.Scala2),
    testFrameworks += new TestFramework("munit.Framework"),
    resolvers ++= Seq(
      Resolver.mavenLocal,
      "Sonatype Nexus" at "https://s01.oss.sonatype.org/content/repositories/releases/"
    ),
    Global / onChangedBuildSource := ReloadOnSourceChanges,
    scalacOptions ++= Seq(
      "-deprecation", // emit warning and location for usages of deprecated APIs
      "-explain", // explain errors in more detail
      "-explain-types", // explain type errors in more detail
      "-feature", // emit warning and location for usages of features that should be imported explicitly
      // "-indent", // allow significant indentation.
      // "-rewrite",
      // "-source",
      // "3.4-migration",
      "-new-syntax", // require `then` and `do` in control expressions.
      // "-print-lines", // show source code line numbers.
      "-unchecked", // enable additional warnings where generated code depends on assumptions
      "-Xkind-projector", // allow `*` as wildcard to be compatible with kind projector
      // "-Werror", // fail the compilation if there are any warnings
      // "-Xmigration", // warn about constructs whose behavior may have changed since version
      "-Xmax-inlines",
      "512",
      // ScalaFX's `onAction = event => { ... }` idiom relies on an implicit conversion that Dotty now
      // warns about (implicit parameters should be provided with a `using` clause); silence just that
      // warning so it doesn't get promoted to an error by -Xfatal-warnings.
      "-Wconf:msg=Implicit parameters should be provided with a `using` clause:s"
    )
  )
  .configure(configureBuildInfo)
  .enablePlugins(ScalafmtPlugin)
  .settings(
    dependencyUpdatesFilter -= moduleFilter(organization = "de.jensd", name = "fontawesomefx-*") | moduleFilter(
      organization = "org.dizitart",
      name = "nitrite"
    )
  )

def assemblySettings(project: Project): Project = project
  .settings(
    assembly / assemblyJarName := s"${name.value}.jar",
    assembly / assemblyMergeStrategy := {
      case PathList("META-INF", "versions", xs @ _*)                => MergeStrategy.discard
      case "META-INF/io.netty.versions.properties"                  => MergeStrategy.first
      case "META-INF/mimetypes.default"                             => MergeStrategy.first
      case "META-INF/mailcap.default"                               => MergeStrategy.first
      case PathList("reference.conf")                               => MergeStrategy.concat
      case PathList("logback.xml")                                  => MergeStrategy.last
      case "license/LICENSE.dom-software.txt"                       => MergeStrategy.first
      case "org/docx4j/fonts/microsoft/MicrosoftFonts.xml"          => MergeStrategy.last
      case "version.conf"                                           => MergeStrategy.concat
      case "validate/ScalapbOptions.class"                          => MergeStrategy.first
      case x if x.startsWith("jakarta/activation/")                 => MergeStrategy.first
      case x if x.startsWith("org/apache/commons/logging/")         => MergeStrategy.first
      case x if x.contains("reflectionconfig.json")                 => MergeStrategy.first
      case x if x.contains("jniconfig-aarch64-android.json")        => MergeStrategy.first
      case x if x.contains("jniconfig-aarch64-darwin.json")         => MergeStrategy.first
      case x if x.contains("jniconfig-arm64-ios.json")              => MergeStrategy.first
      case x if x.contains("reflectionconfig-aarch64-android.json") => MergeStrategy.first
      case x if x.contains("reflectionconfig-arm64-ios.json")       => MergeStrategy.first
      case x if x.contains("resourcebundles")                       => MergeStrategy.first
      case x if x.contains("reflectionconfig-aarch64-darwin.json")  => MergeStrategy.first
      case x if x.contains("reflectionconfig-x86_64-ios.json")      => MergeStrategy.first
      case x if x.contains("reflectionconfig-x86_64-linux.json")    => MergeStrategy.first
      case x if x.contains("jniconfig-x86_64-ios.json")             => MergeStrategy.first
      case x if x.contains("jniconfig-x86_64-darwin.json")          => MergeStrategy.first
      case x if x.contains("jniconfig-x86_64-linux.json")           => MergeStrategy.first
      case x if x.contains("reflectionconfig-x86_64-darwin.json")   => MergeStrategy.first
      case x if x.contains("module-info.class")                     => MergeStrategy.discard
      case x if x.contains("io.netty.versions.properties")          => MergeStrategy.discard
      case x                                                        =>
        val oldStrategy = (assembly / assemblyMergeStrategy).value
        oldStrategy(x)
    },
    assembly / artifact := {
      val art = (assembly / artifact).value
      art.withClassifier(Some("assembly"))
    },
    addArtifact(
      assembly / artifact,
      assembly
    )
  )

def postgresFlywayMigrations(
  schemaName: String,
  migrationLocations: Seq[String] = Seq("filesystem:./flyway"),
  placeholders: Map[String, String] = Map.empty
)(project: Project
): Project = {
  val deployment_environment =
    sys.props.getOrElse("env", sys.env.getOrElse("K8S_ENV", "docker"))
  val password =
    sys.props.getOrElse("password", sys.env.getOrElse("POSTGRES_PASSWORD", ""))
  val username = sys
    .props
    .getOrElse("postgres_user", sys.env.getOrElse("POSTGRES_USER", "postgres"))
  val database = sys
    .props
    .getOrElse(
      "postgres_database",
      sys.env.getOrElse("POSTGRES_DATABASE", "postgres")
    )
  val port = sys
    .props
    .getOrElse("postgres_port", sys.env.getOrElse("POSTGRES_PORT", "5432"))
    .toInt
  val server = sys
    .props
    .getOrElse(
      "postgres_host",
      sys.env.getOrElse("POSTGRES_SERVER_HOST", "localhost")
    )

  val schema = schemaName

  println(
    s"Running migration from $migrationLocations against $schema in $server:$port/$database as role $username"
  )

  project
    .enablePlugins(FlywayPlugin)
    .settings(
      flywayUrl := s"jdbc:postgresql://$server:$port/$database",
      flywayUser := username,
      flywayLocations := migrationLocations,
      flywaySchemas := Seq(schema),
      flywayPassword := password,
      flywayPlaceholders := Map("schema" -> schema) ++ placeholders
    )
}

lazy val commons = project
  .in(file("commons"))
  .configure(commonSettings)
  .settings(
    name := "commons",
    libraryDependencies ++= CommonDependencies
  )

lazy val models = project
  .in(file("models"))
  .configure(commonSettings)
  .settings(
    name := "models",
    libraryDependencies ++= ModelsDependencies
  )

lazy val `persistence-model` = project
  .in(file("persistence-model"))
  .configure(commonSettings)
  .settings(
    name := "persistence-model"
  )
  .dependsOn(models)

lazy val `persistence-svc` = project
  .in(file("persistence-svc"))
  .configure(commonSettings)
  .settings(
    name := "persistence-svc",
    libraryDependencies ++= PersistenceDependencies
  )
  .dependsOn(`persistence-model`)

lazy val `persistence-svc-postgres` = project
  .in(file("persistence-svc-postgres"))
  .configure(commonSettings)
  .enablePlugins(FlywayPlugin)
  .configure(
    postgresFlywayMigrations(
      schemaName = "morphological_analysis"
    )
  )
  .settings(
    name := "persistence-svc-postgres",
    libraryDependencies ++= PersistencePostgresDependencies
  )
  .dependsOn(`persistence-svc`)

lazy val `persistence-svc-nitrite` = project
  .in(file("persistence-svc-nitrite"))
  .configure(commonSettings)
  .settings(
    name := "persistence-svc-nitrite",
    libraryDependencies ++= PersistenceNitriteDependencies
  )
  .dependsOn(commons, `persistence-svc`)

lazy val `fx-support` = project
  .in(file("fx-support"))
  .configure(commonSettings)
  .settings(
    name := "fx-support",
    libraryDependencies ++= CommonUiDependencies
  )
  .dependsOn(commons, models)

lazy val `morphological-analysis-commons-ui` = project
  .in(file("morphological-analysis-commons-ui"))
  .configure(commonSettings)
  .settings(
    name := "morphological-analysis-commons-ui",
    libraryDependencies ++= MorphologicalAnalysisCommonsUi
  )
  .dependsOn(`fx-support`, `persistence-svc-postgres`)

lazy val `token-editor` = project
  .in(file("token-editor"))
  .configure(commonSettings)
  .settings(
    name := "token-editor",
    libraryDependencies ++= TokenEditorDependencies
  )
  .dependsOn(`morphological-analysis-commons-ui`)

lazy val `dependency-graph` = project
  .in(file("dependency-graph"))
  .configure(commonSettings)
  .configure(assemblySettings)
  .settings(
    name := "dependency-graph",
    libraryDependencies ++= DependencyGraphDependencies
  )
  .dependsOn(`morphological-analysis-commons-ui`)

lazy val `data-parser` = project
  .in(file("data-parser"))
  .configure(commonSettings)
  .settings(
    name := "data-parser",
    libraryDependencies ++= DataParserDependencies
  )
  .dependsOn(`persistence-svc-postgres`)

lazy val `data-tools` = project
  .in(file("data-tools"))
  .configure(commonSettings)
  .configure(assemblySettings)
  .settings(
    name := "data-tools",
    assembly / assemblyJarName := "morphological-tools.jar",
    buildInfoPackage := s"${organization.value}.cli",
    libraryDependencies ++= DataTools
  )
  .dependsOn(`examples-generator-common`)

lazy val `morphological-engine` = project
  .in(file("morphological-engine"))
  .configure(commonSettings)
  .settings(
    name := "morphological-engine",
    libraryDependencies ++= MorphologicalEngine
  )
  .dependsOn(commons, models)

lazy val `morphological-engine-generator` = project
  .in(file("morphological-engine-generator"))
  .configure(commonSettings)
  .settings(
    name := "morphological-engine-generator",
    libraryDependencies ++= MorphologicalEngineGenerator
  )
  .dependsOn(`morphological-engine`)

lazy val `morphological-engine-cli` = project
  .in(file("morphological-engine-cli"))
  .configure(commonSettings)
  .configure(assemblySettings)
  .settings(
    name := "morphological-engine-cli",
    libraryDependencies ++= MorphologicalEngineCli,
    buildInfoPackage := organization.value + ".morphologicalengine.cli"
  )
  .dependsOn(`morphological-engine-generator`)

lazy val `morphological-engine-nitrite-persistence` = project
  .in(file("morphological-engine-nitrite-persistence"))
  .configure(commonSettings)
  .settings(
    name := "morphological-engine-nitrite-persistence",
    libraryDependencies ++= PersistenceNitriteDependencies,
    buildInfoPackage := organization.value + ".morphologicalengine.nitrite"
  )
  .dependsOn(`examples-generator-common`)

lazy val `morphological-engine-common-ui` = project
  .in(file("morphological-engine-common-ui"))
  .configure(commonSettings)
  .settings(
    name := "morphological-engine-common-ui",
    libraryDependencies ++= Dependencies.MorphologicalAnalysisCommonsUi,
    buildInfoPackage := organization.value + ".morphologicalengine.common.ui"
  )
  .dependsOn(`fx-support`, `morphological-engine`)

lazy val `morphological-engine-ui` = project
  .in(file("morphological-engine-ui"))
  .configure(commonSettings)
  .settings(
    name := "morphological-engine-ui",
    buildInfoPackage := organization.value + ".morphologicalengine.ui",
    libraryDependencies ++= MorphologicalEngineUi
  )
  .dependsOn(
    `morphological-engine-common-ui`,
    `morphological-engine-generator`,
    `morphological-engine-nitrite-persistence`
  )

lazy val `morphological-engine-server` = project
  .in(file("morphological-engine-server"))
  .configure(commonSettings)
  .settings(
    name := "morphological-engine-server",
    buildInfoPackage := organization.value + ".morphologicalengine.server",
    libraryDependencies ++= MorphologicalEngineServer
  )
  .dependsOn(`morphological-engine-generator`)

lazy val `examples-generator-common` = project
  .in(file("examples-generator-common"))
  .configure(commonSettings)
  .settings(
    name := "examples-generator-common",
    buildInfoPackage := organization.value + ".examples_generator",
    libraryDependencies ++= ExamplesGeneratorCommon
  )
  .dependsOn(`morphological-engine`)

lazy val `examples-generator-ui` = project
  .in(file("examples-generator-ui"))
  .configure(commonSettings)
  .configure(assemblySettings)
  .settings(
    name := "examples-generator-ui",
    buildInfoPackage := organization.value + ".examples_generator.ui",
    libraryDependencies ++= ExamplesGeneratorUi
  )
  .dependsOn(`fx-support`, `examples-generator-common`, `morphological-engine-common-ui`)

lazy val `asciidoc-editor-ui` = project
  .in(file("asciidoc-editor-ui"))
  .configure(commonSettings)
  .configure(assemblySettings)
  .settings(
    name := "asciidoc-editor-ui",
    buildInfoPackage := organization.value + ".asciidoc_editor.ui",
    libraryDependencies ++= ExamplesGeneratorUi
  )
  .dependsOn(`fx-support`)

lazy val root = project
  .in(file("."))
  .configure(commonSettings)
  .settings(
    name := "morphological-analysis"
  )
  .aggregate(
    `data-parser`,
    `data-tools`,
    commons,
    models,
    `persistence-model`,
    `persistence-svc`,
    `persistence-svc-postgres`,
    `persistence-svc-nitrite`,
    `fx-support`,
    `morphological-analysis-commons-ui`,
    `token-editor`,
    `dependency-graph`,
    `morphological-engine`,
    `morphological-engine-nitrite-persistence`,
    `morphological-engine-generator`,
    `morphological-engine-cli`,
    `morphological-engine-common-ui`,
    `morphological-engine-ui`,
    `morphological-engine-server`,
    `examples-generator-ui`,
    `asciidoc-editor-ui`
  )

addCommandAlias("mec-assembly", "morphological-engine-cli / clean; morphological-engine-cli / assembly")
addCommandAlias("dg-assembly", "dependency-graph / clean; dependency-graph / assembly")
addCommandAlias("tools-assembly", "clean; data-tools / assembly")
addCommandAlias(
  "morphologicalengine-ui-run",
  "morphological-engine-ui / runMain com.alphasystem.arabic.morphologicalengine.ui.MorphologicalEngineApp"
)
addCommandAlias(
  "fontawesome-app-run",
  "fx-support / Test / runMain com.alphasystem.fx.ui.FontAwesomeApp"
)
addCommandAlias(
  "keyboard-app-run",
  "fx-support / Test / runMain com.alphasystem.arabic.morphologicalanalysis.ui.RootLettersKeyBoardApp"
)
addCommandAlias(
  "examples-generator-app-run",
  "examples-generator-ui / runMain com.alphasystem.arabic.examples_generator.ui.ExamplesGeneratorApp"
)
addCommandAlias("examples-generator-ui-assembly", "clean; examples-generator-ui / assembly")
addCommandAlias(
  "asciidoc-editor-app-run",
  "asciidoc-editor-ui / runMain com.alphasystem.arabic.asciidoc_editor.ui.AsciiDocEditorApp"
)
