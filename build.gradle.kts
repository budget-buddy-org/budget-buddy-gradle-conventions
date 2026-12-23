plugins {
  `kotlin-dsl`
  `maven-publish`
}

group = "com.budget.buddy"
version = providers.gradleProperty("releaseVersion").getOrElse("0.0.1-SNAPSHOT")

repositories {
  gradlePluginPortal()
  mavenCentral()
}

dependencies {
  implementation(libs.spring.boot.gradle)
  implementation(libs.dependency.management.gradle)
  implementation(libs.sonar.gradle)
  implementation(libs.spotless.gradle)
}

publishing {
  repositories {
    maven {
      name = "GitHubPackages"
      url = uri("https://maven.pkg.github.com/budget-buddy-org/budget-buddy-gradle-conventions")
      credentials {
        username = System.getenv("GITHUB_ACTOR")
        password = System.getenv("GITHUB_TOKEN")
      }
    }
  }
}