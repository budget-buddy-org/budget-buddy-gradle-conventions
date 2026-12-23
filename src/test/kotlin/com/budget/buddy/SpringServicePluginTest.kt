package com.budget.buddy

import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome.SUCCESS
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class SpringServicePluginTest {
  @get:Rule val service = TemporaryFolder()

  @BeforeTest
  fun prepareService() {
    for (path in listOf("settings.gradle.kts", "build.gradle.kts", "src")) {
      File("test-service", path).copyRecursively(service.root.resolve(path))
    }
  }

  private fun runner(vararg arguments: String) =
    GradleRunner.create()
      .withProjectDir(service.root)
      .withArguments(
        *arguments, "--configuration-cache",
        "-PpluginRepository=${System.getProperty("pluginRepository")}",
        "-PpluginVersion=${System.getProperty("pluginVersion")}",
      )
      .forwardOutput()

  private fun runService(vararg arguments: String) =
    runner(
      *arguments, "dependencyInsight", "--dependency", "com.budgetbuddy:budget-buddy-contracts",
      "--configuration", "runtimeClasspath",
    ).build()

  @Test
  fun toolchainDefaultsToJava25AndUsesTheRunnerJdkInCi() {
    service.root.resolve("build.gradle.kts").appendText(
      "\nprintln(\"Toolchain: \" + java.toolchain.languageVersion.get())\n"
    )
    val environment = System.getenv() - "CI"
    val result = runner("help").withEnvironment(environment).build()
    assertContains(result.output, "Toolchain: 25")

    val ci = runner("help").withEnvironment(environment + ("CI" to "true")).build()
    assertContains(ci.output, "Toolchain: ${Runtime.version().feature()}")
  }

  @Test
  fun publishedPluginChecksSpringService() {
    val result = runService("clean", "check")
    assertContains(result.output, "com.budgetbuddy:budget-buddy-contracts:7.0.3")
    for (task in listOf("spotlessJavaCheck", "test", "integrationTest", "jacocoTestReport")) {
      assertEquals(SUCCESS, result.task(":$task")?.outcome, task)
    }
  }

  @Test
  fun serviceCanOverrideContractsWithAnOlderVersion() {
    val result = runService("-PcontractsOverride=7.0.2")
    assertContains(result.output, "com.budgetbuddy:budget-buddy-contracts:{prefer 7.0.3} -> 7.0.2")
  }
}
