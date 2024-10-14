val scala3Version = "3.5.1"

lazy val root = project
  .in(file("."))
  .settings(
    name := "gringotts-clearinghouse",
    version := "0.1.0-SNAPSHOT",

    scalaVersion := scala3Version,

    libraryDependencies ++= Seq(
      "org.scalameta" %% "munit" % "1.0.0" % Test,
      "org.typelevel" %% "cats-effect-testing-scalatest" % "1.5.0" % Test,
      "org.typelevel" %% "cats-effect" % "3.5.4",
      "org.typelevel" %% "log4cats-core" % "2.7.0", 
      "org.typelevel" %% "log4cats-slf4j" % "2.7.0", 
      "ch.qos.logback" % "logback-classic" % "1.5.10"
    )
  )