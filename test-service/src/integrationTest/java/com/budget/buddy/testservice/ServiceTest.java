package com.budget.buddy.testservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import ch.qos.logback.classic.Logger;
import com.budget.buddy.testservice.service.Service;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

@SpringBootTest
class ServiceTest {
  @Test
  void registersServiceWithTelemetryDisabled(
      @Autowired Service service, @Autowired Environment environment) {
    assertEquals("false", environment.getProperty("management.otlp.metrics.export.enabled"));
    assertEquals("false", environment.getProperty("management.tracing.export.enabled"));
    assertEquals("false", environment.getProperty("management.logging.export.otlp.enabled"));
    assertNull(
        ((Logger) LoggerFactory.getLogger("com.budget.buddy")).getAppender("budget-buddy-otlp"));
    assertEquals(42, service.getValue());
  }
}
