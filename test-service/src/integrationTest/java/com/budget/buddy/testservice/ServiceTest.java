package com.budget.buddy.testservice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ServiceTest {
  @Test
  void registersService() {
    try (var context = new AnnotationConfigApplicationContext(Service.class)) {
      assertThat(context.getBean(Service.class).getValue()).isEqualTo(42);
    }
  }
}
