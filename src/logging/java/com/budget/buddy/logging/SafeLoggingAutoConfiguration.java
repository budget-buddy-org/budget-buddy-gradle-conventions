package com.budget.buddy.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.UnsynchronizedAppenderBase;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.logs.Severity;
import java.util.concurrent.TimeUnit;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnBooleanProperty("management.logging.export.otlp.enabled")
public class SafeLoggingAutoConfiguration {
  @Bean(destroyMethod = "stop")
  SafeAppender budgetBuddyLogAppender(OpenTelemetry telemetry) {
    return new SafeAppender(telemetry);
  }

  static final class SafeAppender extends UnsynchronizedAppenderBase<ILoggingEvent> {
    private final Logger source = (Logger) LoggerFactory.getLogger("com.budget.buddy");
    private final io.opentelemetry.api.logs.Logger target;

    SafeAppender(OpenTelemetry telemetry) {
      target = telemetry.getLogsBridge().get("budget-buddy");
      setName("budget-buddy-otlp");
      setContext(source.getLoggerContext());
      start();
      source.addAppender(this);
    }

    @Override
    protected void append(ILoggingEvent event) {
      if (!event.getLevel().isGreaterOrEqual(Level.WARN)) {
        return;
      }
      // Never format the message or copy arguments, MDC, key-values or exceptions.
      boolean error = event.getLevel() == Level.ERROR;
      target.logRecordBuilder()
          .setTimestamp(event.getTimeStamp(), TimeUnit.MILLISECONDS)
          .setSeverity(error ? Severity.ERROR : Severity.WARN)
          .setSeverityText(error ? "ERROR" : "WARN")
          .setBody(error ? "Application failure" : "Application warning")
          .emit();
    }

    @Override
    public void stop() {
      source.detachAppender(this);
      super.stop();
    }
  }
}
