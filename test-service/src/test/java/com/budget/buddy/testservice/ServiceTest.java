package com.budget.buddy.testservice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ServiceTest {
  @Test
  void readsValue() {
    assertEquals(42, new Service().getValue());
  }
}
