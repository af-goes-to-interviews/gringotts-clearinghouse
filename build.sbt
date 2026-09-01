import sbtassembly.AssemblyKeys.assemblyMergeStrategy
import sbtassembly.MergeStrategy

val scala3Version = "3.3.8"

lazy val root = project
  .in(file("."))
  .settings(
    name := "gringotts-clearinghouse",
    version := "1.0",
    scalaVersion := scala3Version,
    semanticdbEnabled := true,
    scalacOptions += "-Wunused:imports",

    libraryDependencies ++= Seq(
      "org.scalameta" %% "munit" % "1.3.4" % Test,
      "org.typelevel" %% "cats-effect-testing-scalatest" % "1.8.0" % Test,
      "org.typelevel" %% "cats-effect" % "3.7.1",
      "org.typelevel" %% "log4cats-core" % "2.8.0",
      "org.typelevel" %% "log4cats-slf4j" % "2.8.0",
      "ch.qos.logback" % "logback-classic" % "1.6.3"
    ),
    assembly / mainClass := Some("com.gringotts.GringottsClearinghouse"),
    assembly / assemblyMergeStrategy := {
      case "module-info.class" => MergeStrategy.discard
      case x => MergeStrategy.first
    }
  )
