package com.autotestflow.service;

import com.autotestflow.dto.request.TestStepRequest;
import com.autotestflow.entity.enums.StepAction;
import com.autotestflow.exception.BadRequestException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StepValidatorTest {

    private final StepValidator validator = new StepValidator();

    private static TestStepRequest navigate(String url) {
        return new TestStepRequest(StepAction.NAVIGATE, null, null, url, null, null);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://example.com/login",
            "http://localhost:8080",
            "HTTPS://EXAMPLE.COM",
            "data:text/html,<h1>Xin chào</h1>",
    })
    void acceptsWebUrls(String url) {
        assertThatCode(() -> validator.validate(1, navigate(url))).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "file:///C:/Windows/win.ini",
            "file:///etc/passwd",
            "FILE:///etc/passwd",
            "javascript:alert(1)",
            "chrome://settings",
            "view-source:https://example.com",
            "example.com",
            "not a url",
            "https://",
    })
    void rejectsLocalFilesAndOtherSchemes(String url) {
        assertThatThrownBy(() -> validator.validate(3, navigate(url)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Step 3 (NAVIGATE)")
                .hasMessageContaining("http://, https:// or data:");
    }
}
