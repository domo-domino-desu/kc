rootProject.name = "kc"

pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    maven("https://jitpack.io")
  }
}

include(":shared")

include(":androidApp")

include(":desktopApp")

// Managed GitHub workflows (including dependency submission) also evaluate Settings.
fun sharedBuildDirectory(): File {
  providers.gradleProperty("dddKtPath").orNull?.let {
    return file(it)
  }
  if (System.getenv("GITHUB_ACTIONS") != "true") return file("../ddd-kt")

  val revision = file("gradle/ddd-kt.commit").readText().trim()
  require(revision.matches(Regex("[0-9a-f]{40}"))) { "Invalid ddd-kt revision" }
  val directory = file(".dependencies/ddd-kt-$revision")
  if (!directory.resolve("settings.gradle.kts").isFile) {
    directory.mkdirs()
    fun git(vararg args: String) {
      val process = ProcessBuilder("git", *args).directory(directory).inheritIO().start()
      check(process.waitFor() == 0) { "Cannot check out ddd-kt at $revision" }
    }
    git("init", "--quiet")
    git("fetch", "--quiet", "--depth=1", "https://github.com/domo-domino-desu/ddd-kt.git", revision)
    git("checkout", "--quiet", "--detach", revision)
  }
  return directory
}

val sharedBuild = sharedBuildDirectory()

apply(from = sharedBuild.resolve("gradle/security-updates.settings.gradle.kts"))

includeBuild(sharedBuild) {
  name = "ddd-kt"
  dependencySubstitution {
    listOf("platform", "ui", "translation").forEach { name ->
      substitute(module("ddd.kt:$name")).using(project(":$name"))
    }
  }
}
