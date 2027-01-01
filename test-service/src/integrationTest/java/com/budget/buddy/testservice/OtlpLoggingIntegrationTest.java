package com.budget.buddy.testservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Logger;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.tracing.Tracer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.builder.SpringApplicationBuilder;

class OtlpLoggingIntegrationTest {
  private final LinkedBlockingQueue<byte[]> batches = new LinkedBlockingQueue<>();

  private HttpServer receiver(boolean retry) throws IOException {
    var receiver = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    var attempts = new AtomicInteger();
    receiver.createContext(
        "/v1/logs",
        exchange -> {
          try (exchange) {
            var bytes = exchange.getRequestBody().readAllBytes();
            if (retry && attempts.getAndIncrement() == 0) {
              exchange.sendResponseHeaders(503, -1);
              return;
            }
            batches.add(bytes);
            exchange.getResponseHeaders().set("Content-Type", "application/x-protobuf");
            exchange.sendResponseHeaders(200, -1);
          }
        });
    receiver.start();
    return receiver;
  }

  @Test
  void flushesStandaloneLogAtShutdown() throws Exception {
    var receiver = receiver(false);
    try {
      try (var context =
          new SpringApplicationBuilder(TestServiceApplication.class)
              .run(
                  "--server.address=127.0.0.1",
                  "--server.port=0",
                  "--management.logging.export.otlp.enabled=true",
                  "--management.opentelemetry.logging.export.otlp.endpoint=http://127.0.0.1:"
                      + receiver.getAddress().getPort()
                      + "/v1/logs")) {
        assertEquals(
            "false", context.getEnvironment().getProperty("management.tracing.export.enabled"));
        LoggerFactory.getLogger(getClass()).warn("shutdown-warning");
      }
      var batch = batches.poll(5, TimeUnit.SECONDS);
      assertNotNull(batch);
      String payload = new String(batch, StandardCharsets.ISO_8859_1);
      assertTrue(payload.contains("shutdown-warning"));
    } finally {
      receiver.stop(0);
    }
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 1})
  void exportsCorrelatedApplicationDiagnostics(int sampling) throws Exception {
    var receiver = receiver(sampling == 0);
    var root = (Logger) LoggerFactory.getLogger("com.budget.buddy");
    var log = LoggerFactory.getLogger(getClass());
    try (var context =
        new SpringApplicationBuilder(TestServiceApplication.class)
            .run(
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.application.name=log-fixture",
                "--management.tracing.export.enabled=true",
                "--management.tracing.export.otlp.enabled=false",
                "--management.tracing.sampling.probability=" + sampling,
                "--management.logging.export.otlp.enabled=true",
                "--management.opentelemetry.logging.export.otlp.endpoint=http://127.0.0.1:"
                    + receiver.getAddress().getPort()
                    + "/v1/logs")) {
      assertNotNull(root.getAppender("budget-buddy-otlp"));
      var tracer = context.getBean(Tracer.class);
      var span = tracer.nextSpan().name("test").start();
      try (var scope = tracer.withSpan(span);
          var ignored = MDC.putCloseable("userId", "CANARY")) {
        log.info("CANARY");
        LoggerFactory.getLogger("io.opentelemetry.test").warn("CANARY");
        log.atWarn().addKeyValue("secret", "CANARY").log("Request failed with HTTP {}", 503);
        log.error("Fixture failure", new IllegalArgumentException("invalid fixture"));
      } finally {
        span.end();
      }
      var batch = batches.poll(20, TimeUnit.SECONDS);
      assertNotNull(batch);
      String payload = new String(batch, StandardCharsets.ISO_8859_1);
      assertTrue(payload.contains("log-fixture"));
      assertFalse(payload.contains("CANARY"));
      assertEquals(2, payload.split("Request failed with HTTP 503", -1).length);
      assertEquals(2, payload.split("Fixture failure", -1).length);
      assertTrue(payload.contains(getClass().getName()));
      assertTrue(payload.contains("exception.type"));
      assertTrue(payload.contains("java.lang.IllegalArgumentException"));
      assertTrue(payload.contains("exception.message"));
      assertTrue(payload.contains("invalid fixture"));
      assertTrue(payload.contains("exception.stacktrace"));
      assertTrue(payload.contains("OtlpLoggingIntegrationTest.java:"));
      String hex = HexFormat.of().formatHex(batch);
      assertTrue(hex.contains(span.context().traceId()));
      assertTrue(hex.contains(span.context().spanId()));
    } finally {
      receiver.stop(0);
    }
    assertNull(root.getAppender("budget-buddy-otlp"));
  }
}
