package com.budget.buddy

plugins {
  java
  jacoco
  id("org.springframework.boot")
  id("io.spring.dependency-management")
  id("org.sonarqube")
  id("com.diffplug.spotless")
}

group = "com.budget.buddy"

repositories {
  mavenCentral()
  fun githubPackages(repository: String, module: String) = maven {
    name = repository
    url = uri("https://maven.pkg.github.com/budget-buddy-org/$repository")
    content { includeModule("com.budget.buddy", module) }

    // Dependabot authenticates through its proxy.
    val actor = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
    val token = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
    if (!actor.isNullOrBlank() && !token.isNullOrBlank()) {
      credentials {
        username = actor
        password = token
      }
    }
  }
  githubPackages("budget-buddy-contracts", "budget-buddy-contracts")
  githubPackages("budget-buddy-gradle-conventions", "budget-buddy-logging")
}

spotless {
  java {
    importOrder()
    removeUnusedImports()
    shortenFullyQualifiedTypes()
    googleJavaFormat()
  }
}

java {
  toolchain {
    languageVersion = JavaLanguageVersion.of(25)
  }
}

val loggingVersion = checkNotNull(javaClass.getResourceAsStream("/budget-buddy-logging.version"))
  .bufferedReader().use { it.readText().trim() }

dependencies {
  runtimeOnly("com.budget.buddy:budget-buddy-logging:$loggingVersion")
  implementation("com.budget.buddy:budget-buddy-contracts") {
    version { prefer("10.0.0") }
  }
  implementation("org.springframework.boot:spring-boot-starter-webmvc")
  implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
  implementation("org.springframework.boot:spring-boot-starter-validation")
  implementation("org.springframework.boot:spring-boot-starter-actuator")
  implementation("io.micrometer:micrometer-registry-otlp")
  implementation("org.springframework.boot:spring-boot-starter-opentelemetry") {
    exclude(group = "io.opentelemetry", module = "opentelemetry-exporter-sender-okhttp")
  }
  runtimeOnly("io.opentelemetry:opentelemetry-exporter-sender-jdk")
  implementation("org.jspecify:jspecify")

  annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")

  testImplementation("org.springframework.boot:spring-boot-starter-test")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Services import these defaults explicitly so their own application files stay intact.
tasks.processResources {
  val defaults = """
    management.otlp.metrics.export.enabled=false
    management.tracing.export.enabled=false
    management.logging.export.otlp.enabled=false
  """.trimIndent()
  inputs.property("observabilityDefaults", defaults)
  doLast {
    destinationDir.resolve("budget-buddy-observability.properties").writeText(defaults)
  }
}

dependencyLocking {
  lockAllConfigurations()
}

@Suppress("UnstableApiUsage")
testing {
  suites {
    getByName<JvmTestSuite>("test") {
      useJUnitJupiter()
    }

    register<JvmTestSuite>("integrationTest") {
      useJUnitJupiter()
      dependencies {
        implementation(project())
        implementation("org.springframework.boot:spring-boot-starter-webmvc-test")
        implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server-test")
      }

      targets {
        all {
          testTask.configure {
            shouldRunAfter(tasks.named("test"))
          }
        }
      }
    }
  }
}

configurations {
  named("integrationTestImplementation") {
    extendsFrom(configurations.testImplementation.get())
  }
}

tasks.named<Test>("test") {
  finalizedBy(tasks.jacocoTestReport)
}

tasks.named<Test>("integrationTest") {
  finalizedBy(tasks.jacocoTestReport)
}

tasks.named("check") {
  dependsOn(tasks.named("integrationTest"))
}

tasks.jacocoTestReport {
  dependsOn(tasks.test)
  mustRunAfter(tasks.named("integrationTest"))
  reports {
    xml.required = true
  }
  executionData(fileTree(layout.buildDirectory).include("jacoco/integrationTest.exec"))
  classDirectories.setFrom(sourceSets.main.get().output.asFileTree.matching {
    exclude("**/generated/**", "**/Application.class")
  })
}

sonar {
  properties {
    property("sonar.projectKey", "budget-buddy-org_${rootProject.name}")
    property("sonar.organization", "budget-buddy-org")
    property("sonar.host.url", "https://sonarcloud.io")
  }
}

tasks.named("sonar") {
  dependsOn(tasks.jacocoTestReport)
  dependsOn(tasks.named("integrationTest"))
}
