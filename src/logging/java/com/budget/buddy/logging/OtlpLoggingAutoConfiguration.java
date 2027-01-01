package com.budget.buddy.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.filter.ThresholdFilter;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnBooleanProperty("management.logging.export.otlp.enabled")
public class OtlpLoggingAutoConfiguration {
  @Bean
  AutoCloseable budgetBuddyLogAppender(OpenTelemetry telemetry) {
    var source = (Logger) LoggerFactory.getLogger("com.budget.buddy");
    var threshold = new ThresholdFilter();
    threshold.setLevel("WARN");
    threshold.start();

    var appender = new OpenTelemetryAppender();
    appender.setName("budget-buddy-otlp");
    appender.setContext(source.getLoggerContext());
    appender.addFilter(threshold);
    appender.setMdcAttributesExcluded("*");
    appender.setKeyValuePairAttributesExcluded("*");
    appender.start();
    appender.setOpenTelemetry(telemetry);
    source.addAppender(appender);
    return () -> {
      source.detachAppender(appender);
      appender.stop();
      threshold.stop();
    };
  }
}
