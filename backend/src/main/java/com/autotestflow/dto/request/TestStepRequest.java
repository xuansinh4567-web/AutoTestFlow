package com.autotestflow.dto.request;

import com.autotestflow.entity.enums.LocatorType;
import com.autotestflow.entity.enums.StepAction;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TestStepRequest(
        @NotNull StepAction action,
        LocatorType locatorType,
        @Size(max = 500) String locatorValue,
        @Size(max = 1000) String inputValue,
        @Size(max = 1000) String expectedValue,
        @Min(0) @Max(120_000) Integer timeoutMs
) {}
