package com.budget.buddy.testservice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ServiceTest {
  @Test
  void registersService() {
    try (var context = new AnnotationConfigApplicationContext(Service.class)) {
      assertEquals(42, context.getBean(Service.class).getValue());
    }
  }
}
