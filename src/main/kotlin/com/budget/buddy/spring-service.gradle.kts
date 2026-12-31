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
  maven {
    name = "GitHubPackages"
    url = uri("https://maven.pkg.github.com/budget-buddy-org/budget-buddy-contracts")
    content { includeModule("com.budget.buddy", "budget-buddy-contracts") }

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

dependencies {
  implementation("com.budget.buddy:budget-buddy-contracts") {
    version { prefer("10.0.0") }
  }
  implementation("org.springframework.boot:spring-boot-starter-webmvc")
  implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
  implementation("org.springframework.boot:spring-boot-starter-validation")
  implementation("org.springframework.boot:spring-boot-starter-actuator")
  implementation("io.micrometer:micrometer-registry-otlp")
  runtimeOnly("org.springframework.boot:spring-boot-opentelemetry")
  implementation("org.jspecify:jspecify")

  annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")

  testImplementation("org.springframework.boot:spring-boot-starter-test")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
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
