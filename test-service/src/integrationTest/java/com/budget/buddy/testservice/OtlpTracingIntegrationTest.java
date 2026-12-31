package com.budget.buddy.testservice;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.tracing.Tracer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.HexFormat;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.web.client.RestClient;

class OtlpTracingIntegrationTest {

  @Test
  void propagatesAndExportsTheSameTrace() throws IOException, InterruptedException {
    var receiver = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    var parent = new AtomicReference<String>();
    var batches = new LinkedBlockingQueue<byte[]>();
    receiver.createContext(
        "/api",
        exchange -> {
          try (exchange) {
            parent.set(exchange.getRequestHeaders().getFirst("traceparent"));
            exchange.sendResponseHeaders(204, -1);
          }
        });
    receiver.createContext(
        "/v1/traces",
        exchange -> {
          try (exchange) {
            batches.add(exchange.getRequestBody().readAllBytes());
            exchange.getResponseHeaders().set("Content-Type", "application/x-protobuf");
            exchange.sendResponseHeaders(200, -1);
          }
        });
    receiver.start();
    String base = "http://127.0.0.1:" + receiver.getAddress().getPort();
    try (var context =
        new SpringApplicationBuilder(TestServiceApplication.class)
            .run(
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--management.tracing.export.enabled=true",
                "--management.tracing.sampling.probability=1",
                "--management.opentelemetry.tracing.export.schedule-delay=100ms",
                "--management.opentelemetry.tracing.export.otlp.endpoint=" + base + "/v1/traces")) {
      var tracer = context.getBean(Tracer.class);
      var span = tracer.nextSpan().name("test-request").start();
      try (var scope = tracer.withSpan(span)) {
        context
            .getBean(RestClient.Builder.class)
            .build()
            .get()
            .uri(base + "/api")
            .retrieve()
            .toBodilessEntity();
      } finally {
        span.end();
      }
      String traceId = span.context().traceId();
      assertNotNull(parent.get());
      assertTrue(parent.get().matches("00-" + traceId + "-[0-9a-f]{16}-0[13]"), parent.get());
      var batch = batches.poll(10, TimeUnit.SECONDS);
      assertNotNull(batch);
      assertTrue(HexFormat.of().formatHex(batch).contains(traceId));
    } finally {
      receiver.stop(0);
    }
  }
}
