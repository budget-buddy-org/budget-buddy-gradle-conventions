package com.budget.buddy

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome.SUCCESS

class SpringServicePluginTest {
  private fun runService(vararg arguments: String) =
    GradleRunner.create()
      .withProjectDir(File("test-service"))
      .withArguments(
        *arguments, "--configuration-cache",
        "dependencyInsight", "--dependency", "com.budget.buddy:budget-buddy-contracts",
        "--configuration", "runtimeClasspath",
        "-PpluginRepository=${System.getProperty("pluginRepository")}",
        "-PpluginVersion=${System.getProperty("pluginVersion")}",
      )
      .forwardOutput()
      .build()

  @Test
  fun publishedPluginChecksSpringService() {
    val result = runService("clean", "check")
    assertContains(result.output, "com.budget.buddy:budget-buddy-contracts:10.0.0")
    for (task in listOf("spotlessJavaCheck", "test", "integrationTest", "jacocoTestReport")) {
      assertEquals(SUCCESS, result.task(":$task")?.outcome, task)
    }
  }

  @Test
  fun serviceCanPinContractsVersion() {
    val result = runService("-PcontractsOverride=8.0.0!!")
    assertContains(result.output, "com.budget.buddy:budget-buddy-contracts:{strictly 8.0.0} -> 8.0.0")
  }
}
