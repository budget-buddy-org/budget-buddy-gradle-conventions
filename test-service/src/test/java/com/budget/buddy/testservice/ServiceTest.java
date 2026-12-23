package com.budget.buddy.testservice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ServiceTest {
  @Test
  void readsValue() {
    assertThat(new Service().getValue()).isEqualTo(42);
  }
}
