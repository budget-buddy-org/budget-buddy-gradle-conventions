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

// Keep Spring and Logback runtime classes off the Gradle plugin classpath.
val logbackAppender = "io.opentelemetry.instrumentation:opentelemetry-logback-appender-1.0:2.34.0-alpha"
val loggingSource = sourceSets.create("logging")
dependencies {
  val compileOnly = loggingSource.compileOnlyConfigurationName
  add(compileOnly, platform("org.springframework.boot:spring-boot-dependencies:${libs.versions.spring.boot.get()}"))
  add(compileOnly, "org.springframework.boot:spring-boot-autoconfigure")
  add(compileOnly, "io.opentelemetry:opentelemetry-api")
  add(compileOnly, logbackAppender)
  add(compileOnly, "ch.qos.logback:logback-classic")
}

val loggingJar = tasks.register<Jar>("loggingJar") {
  archiveBaseName.set("budget-buddy-logging")
  from(loggingSource.output)
}

publishing.publications.create<MavenPublication>("logging") {
  artifactId = "budget-buddy-logging"
  artifact(loggingJar)
  val (group, module, version) = logbackAppender.split(":")
  pom.withXml {
    val dependency = asNode().appendNode("dependencies").appendNode("dependency")
    dependency.appendNode("groupId", group)
    dependency.appendNode("artifactId", module)
    dependency.appendNode("version", version)
    dependency.appendNode("scope", "runtime")
  }
}

tasks.processResources {
  val release = project.version.toString()
  inputs.property("release", release)
  filesMatching("budget-buddy-logging.version") { expand("version" to release) }
}
