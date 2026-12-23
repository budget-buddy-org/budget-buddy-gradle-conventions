package com.budget.buddy

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome.SUCCESS

class SpringServicePluginTest {
  @Test
  fun publishedPluginChecksSpringService() {
    val result = GradleRunner.create()
      .withProjectDir(File("test-service"))
      .withArguments(
        "clean", "check", "--configuration-cache",
        "-PpluginRepository=${System.getProperty("pluginRepository")}",
        "-PpluginVersion=${System.getProperty("pluginVersion")}",
      )
      .forwardOutput()
      .build()

    for (task in listOf("spotlessJavaCheck", "test", "integrationTest", "jacocoTestReport")) {
      assertEquals(SUCCESS, result.task(":$task")?.outcome, task)
    }
  }
}
