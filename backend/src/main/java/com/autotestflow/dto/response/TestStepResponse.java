package com.autotestflow.dto.response;

import com.autotestflow.entity.enums.LocatorType;
import com.autotestflow.entity.enums.StepAction;

public record TestStepResponse(Long id, Integer stepOrder, StepAction action, LocatorType locatorType,
                               String locatorValue, String inputValue, String expectedValue,
                               Integer timeoutMs) {}
