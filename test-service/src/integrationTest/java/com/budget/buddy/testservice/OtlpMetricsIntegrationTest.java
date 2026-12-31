package com.budget.buddy.testservice;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import io.micrometer.registry.otlp.OtlpMetricsSender;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@TestPropertySource(
    properties = {
      "management.otlp.metrics.export.enabled=true",
      "management.otlp.metrics.export.url=http://collector.invalid/v1/metrics",
      "management.otlp.metrics.export.step=1s"
    })
class OtlpMetricsIntegrationTest {

  @MockitoBean private OtlpMetricsSender sender;

  @Test
  void publishesMetricsToConfiguredCollector() throws Exception {
    verify(sender, timeout(10000).atLeastOnce())
        .send(
            argThat(request ->
                "http://collector.invalid/v1/metrics".equals(request.getAddress())
                    && request.getMetricsData().length > 0));
  }
}
