package com.budget.buddy

import java.io.File
import kotlin.test.Test
import org.assertj.core.api.Assertions.assertThat
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome.SUCCESS

class SpringServicePluginTest {
  private fun runService(vararg arguments: String) =
    GradleRunner.create()
      .withProjectDir(File("test-service"))
      .withArguments(
        *arguments,
        "--configuration-cache",
        "dependencyInsight",
        "--dependency",
        "com.budgetbuddy:budget-buddy-contracts",
        "--configuration",
        "runtimeClasspath",
        "-PpluginRepository=${System.getProperty("pluginRepository")}",
        "-PpluginVersion=${System.getProperty("pluginVersion")}",
      )
      .forwardOutput()
      .build()

  @Test
  fun publishedPluginChecksSpringService() {
    val result = runService("clean", "check")
    assertThat(result.output).contains("com.budgetbuddy:budget-buddy-contracts:7.0.3")
    for (task in listOf("spotlessJavaCheck", "test", "integrationTest", "jacocoTestReport")) {
      assertThat(result.task(":$task")?.outcome).`as`(task).isEqualTo(SUCCESS)
    }
  }

  @Test
  fun serviceCanOverrideContractsWithAnOlderVersion() {
    val result = runService("-PcontractsOverride=7.0.2")
    assertThat(result.output)
      .contains("com.budgetbuddy:budget-buddy-contracts:{prefer 7.0.3} -> 7.0.2")
  }
}
