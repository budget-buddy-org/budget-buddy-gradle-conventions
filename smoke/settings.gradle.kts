pluginManagement {
  repositories {
    mavenLocal { content { includeGroupByRegex("com[.]budget[.]buddy.*") } }
    gradlePluginPortal()
    mavenCentral()
  }
}

rootProject.name = "smoke"
