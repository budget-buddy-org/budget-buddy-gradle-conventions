plugins {
  java
  `jvm-test-suite`
  jacoco
  id("org.springframework.boot")
  id("io.spring.dependency-management")
  id("org.sonarqube")
  id("com.diffplug.spotless")
}

group = "com.budget.buddy"

repositories {
  maven {
    name = "GitHubPackages"
    url = uri("https://maven.pkg.github.com/budget-buddy-org/budget-buddy-contracts")
    credentials {
      username = project.findProperty("gpr.user") as String? ?: System.getenv("GITHUB_ACTOR")
      password = project.findProperty("gpr.key") as String? ?: System.getenv("GITHUB_TOKEN")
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

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
  implementation(catalog.findLibrary("budget-buddy-contracts").get())
  implementation("org.springframework.boot:spring-boot-starter-webmvc")
  implementation("org.springframework.boot:spring-boot-starter-security")
  implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
  implementation("org.springframework.boot:spring-boot-starter-validation")
  implementation("org.springframework.boot:spring-boot-starter-actuator")
  implementation("org.jspecify:jspecify")

  annotationProcessor("org.projectlombok:lombok")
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
        implementation("org.springframework.boot:spring-boot-starter-security-test")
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
  compileOnly {
    extendsFrom(configurations.annotationProcessor.get())
  }
  testCompileOnly {
    extendsFrom(configurations.compileOnly.get())
  }
  testAnnotationProcessor {
    extendsFrom(configurations.annotationProcessor.get())
  }
  named("integrationTestImplementation") {
    extendsFrom(configurations.testImplementation.get())
  }
  named("integrationTestCompileOnly") {
    extendsFrom(configurations.testCompileOnly.get())
  }
  named("integrationTestAnnotationProcessor") {
    extendsFrom(configurations.testAnnotationProcessor.get())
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
  executionData(fileTree(layout.buildDirectory).include("jacoco/*.exec"))
  classDirectories.setFrom(files(classDirectories.files.map {
    fileTree(it).matching {
      exclude("**/generated/**", "**/Application.class")
    }
  }))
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