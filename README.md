# Budget Buddy Gradle conventions

`com.budget.buddy.spring-service` configures Java 25 Spring MVC services with
OAuth2 resource server security, validation, Actuator, JSpecify,
dependency locking, Spotless, JUnit Jupiter, JaCoCo and SonarCloud.
The plugin adds `com.budget.buddy:budget-buddy-contracts` with a preferred version
of `10.0.0`. Services inherit this default and can override it when needed.
Since 9.0.0 contracts uses `java.util.Currency` for currency fields and summary query parameters.
When upgrading, update Java callers and refresh the contracts entry in the service lockfile.

## Use in a service

The plugin sets the Java toolchain to 25. Shared workflows v5.1.1 install the
same JDK by default, so services can omit the Java version file.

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
  id("com.budget.buddy.spring-service") version "1.5.0"
}
```

Services that still need the old string signatures can temporarily pin contracts 8.

```kotlin
dependencies {
  implementation("com.budget.buddy:budget-buddy-contracts:8.0.0!!")
}
```

## Spring package structure

Use the Java package root `com.budget.buddy.<service>` for each service.
`<service>` is a short, lower-case service name, not the Maven artifact name or a
transformation of it. Do not add underscores or repeat the organization or
artifact name inside the package root. For example:

```text
com.budget.buddy.accounts
com.budget.buddy.reporting
com.budget.buddy.testservice
```

Put the `@SpringBootApplication` class in the service root. It is the component
scan root, so components in subpackages are discovered from the root without
duplicating component-scan configuration.

Services may organize subpackages by domain or responsibility, depending on
what makes the code easier to understand. Both forms are valid:

```text
com.budget.buddy.accounts.domain
com.budget.buddy.accounts.application
com.budget.buddy.accounts.infrastructure
```

This guidance does not prescribe a single subpackage tree or require layer,
domain, or responsibility names. The convention plugin does not inspect or
enforce Java package names.

Generated public contracts are a separate, versioned API surface. Keep generated
contract packages distinct from the service implementation package and its
domain model. For example, a generated contract namespace may be
`com.budget.buddy.contracts.v10` and should not be renamed merely to match an
individual service package.

Set the root project name to the repository name for the SonarCloud key.
Run `./gradlew build --write-locks` when adopting the plugin and review the lockfile.
Put integration tests in `src/integrationTest/java`. The service's `check` runs
both suites and formatting checks. The XML coverage report combines both suites.

## OTLP metrics

The plugin supplies Micrometer's OTLP registry and Spring Boot's OpenTelemetry
configuration module. Keep a distinct `spring.application.name` in each service.
Spring Boot enables the registry when present, so set this default in each
service's application.yaml before upgrading.

```yaml
management:
  otlp:
    metrics:
      export:
        enabled: false
```

Enable each deployment separately with `MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED=true`
and set `MANAGEMENT_OTLP_METRICS_EXPORT_URL` to the collector's full HTTP
metrics endpoint, including `/v1/metrics`. Keep credentials on the collector.

## Verify and release

Run `./gradlew check` with JDK 25. It validates the plugin, publishes a test version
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
