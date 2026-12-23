pluginManagement {
  plugins {
    id("com.budget.buddy.spring-service") version providers.gradleProperty("pluginVersion").get()
  }
  repositories {
    maven(providers.gradleProperty("pluginRepository").get())
    gradlePluginPortal()
    mavenCentral()
  }
}

rootProject.name = "test-service"
