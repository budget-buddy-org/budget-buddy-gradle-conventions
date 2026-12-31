package com.budget.buddy.testservice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.budget.buddy.testservice.service.Service;
import org.junit.jupiter.api.Test;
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
    assertEquals(42, service.getValue());
  }
}
