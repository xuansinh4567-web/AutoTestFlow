package com.autotestflow.service;

import com.autotestflow.dto.request.TestStepRequest;
import com.autotestflow.exception.BadRequestException;
import org.springframework.stereotype.Component;

/** Kiểm tra các trường bắt buộc theo từng loại action, báo lỗi sớm thay vì để Selenium fail. */
@Component
public class StepValidator {

    public void validate(int order, TestStepRequest s) {
        switch (s.action()) {
            case NAVIGATE -> require(order, s, isBlank(s.inputValue()), "inputValue (URL) is required");
            case CLICK, CLEAR, ASSERT_VISIBLE -> requireLocator(order, s);
            case TYPE -> {
                requireLocator(order, s);
                require(order, s, s.inputValue() == null, "inputValue is required");
            }
            case ASSERT_TEXT -> {
                requireLocator(order, s);
                require(order, s, isBlank(s.expectedValue()), "expectedValue is required");
            }
            case ASSERT_TITLE, ASSERT_URL ->
                    require(order, s, isBlank(s.expectedValue()), "expectedValue is required");
            case WAIT -> require(order, s, s.timeoutMs() == null && s.locatorType() == null,
                    "timeoutMs or locator is required");
            case SCREENSHOT -> { /* no-op */ }
        }
    }

    private void requireLocator(int order, TestStepRequest s) {
        require(order, s, s.locatorType() == null || isBlank(s.locatorValue()),
                "locatorType and locatorValue are required");
    }

    private void require(int order, TestStepRequest s, boolean invalid, String msg) {
        if (invalid) throw new BadRequestException("Step " + order + " (" + s.action() + "): " + msg);
    }

    private static boolean isBlank(String v) {
        return v == null || v.isBlank();
    }
}
