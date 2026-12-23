package com.budget.buddy.testservice;

import lombok.Getter;
import org.springframework.stereotype.Component;

@Component
public class Service {
  @Getter private final int value = 42;
}
