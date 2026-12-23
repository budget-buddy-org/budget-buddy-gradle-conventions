# Budget Buddy Gradle conventions

`com.budget.buddy.spring-service` configures Spring MVC services with
OAuth2 resource server security, validation, Actuator, JSpecify,
dependency locking, Spotless, JUnit Jupiter, JaCoCo and SonarCloud.
The plugin adds `com.budgetbuddy:budget-buddy-contracts` with a preferred version
of `7.0.3`. Services inherit this default and can override it when needed.

## Use in a service

The plugin and shared workflows default to Java 25. To override the toolchain,
pass `java-version` to the shared Java workflows. They install that JDK and
set the Gradle project property `budgetBuddyJavaVersion`. For local builds,
use `./gradlew build -PbudgetBuddyJavaVersion=26` with that JDK installed.

Add the plugin repository to `settings.gradle.kts`. Use a token with package
read access to both the conventions and contracts repositories.

```kotlin
pluginManagement {
  repositories {
    maven {
      url = uri("https://maven.pkg.github.com/budget-buddy-org/budget-buddy-gradle-conventions")
      content {
        includeGroup("com.budget.buddy")
        includeGroup("com.budget.buddy.spring-service")
      }
      credentials {
        username = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
        password = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
      }
    }
    gradlePluginPortal()
    mavenCentral()
  }
}
```

In `build.gradle.kts`, replace the example version with the published version.

```kotlin
plugins {
  id("com.budget.buddy.spring-service") version "1.0.1"
}
```

To override the contracts default, declare the desired version in the service.
For example, a service that still needs 7.0.2 can use the following dependency.

```kotlin
dependencies {
  implementation("com.budgetbuddy:budget-buddy-contracts:7.0.2")
}
```

Set the root project name to the repository name for the SonarCloud key.
Run `./gradlew build --write-locks` when adopting the plugin and review the lockfile.
Put integration tests in `src/integrationTest/java`. The service's `check` runs
both suites and formatting checks. The XML coverage report combines both suites.

## Verify and release

Run `./gradlew check` with JDK 25.
It validates the plugin, publishes a test version
to an isolated Maven repository under `build/`, and tests a service that resolves
the plugin by ID. Set `GITHUB_ACTOR` and `GITHUB_TOKEN` with read access to
the contracts package for the isolated TestKit build.

PRs run the shared Gradle build and Conventional Commit title check. The shared
workflow authenticates to SonarCloud with GitHub OIDC for trusted PRs and main.
Fork and Dependabot PRs run the build without Sonar analysis.
After dependency changes, run `./gradlew build --write-locks` and review `gradle.lockfile`.

Use squash merges and preserve the title. After verification on main, the
shared release workflow analyzes commits. Breaking changes trigger major releases, features
trigger minor releases, and fixes, performance improvements and reverts trigger
patches. Manual CI runs preview releases.

Install the release GitHub App on this repository and grant access to
`RELEASE_BOT_ID` and `RELEASE_BOT_PRIVATE_KEY`. The app creates a GitHub release.
Publishing a stable release tagged `vX.Y.Z` triggers publication of the plugin
JAR and marker to GitHub Packages at version `X.Y.Z`. Grant consuming repositories
read access to both packages. If publication fails, inspect the Publish plugin
run and package versions before retrying.
