plugins {
  `kotlin-dsl`
  `maven-publish`
  alias(libs.plugins.sonarqube)
}

group = "com.budget.buddy"

repositories {
  gradlePluginPortal()
  mavenCentral()
}

dependencies {
  implementation(libs.spring.boot.gradle)
  implementation(libs.dependency.management.gradle)
  implementation(libs.sonar.gradle)
  implementation(libs.spotless.gradle)

  testImplementation(kotlin("test"))
}

val testRepository = layout.buildDirectory.dir("test-repository")

publishing {
  repositories {
    maven {
      name = "test"
      url = uri(testRepository)
    }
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

tasks.test {
  dependsOn("publishAllPublicationsToTestRepository")
  inputs.dir(testRepository)
  inputs.files(fileTree("test-service") { exclude("build/**", ".gradle/**") })
  systemProperty("pluginRepository", testRepository.get().asFile.toURI())
  systemProperty("pluginVersion", project.version)
}

dependencyLocking {
  lockAllConfigurations()
}

sonar {
  properties {
    property("sonar.projectKey", "budget-buddy-org_budget-buddy-gradle-conventions")
    property("sonar.organization", "budget-buddy-org")
    property("sonar.gradle.scanAll", "true")
  }
}

// The functional test repository is populated only by the test lifecycle.
afterEvaluate {
  tasks.named("publish") {
    setDependsOn(listOf("publishAllPublicationsToGitHubPackagesRepository"))
  }
}
