package com.autotestflow.service;

import com.autotestflow.dto.request.TestStepRequest;
import com.autotestflow.entity.enums.StepAction;
import com.autotestflow.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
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

    @ParameterizedTest
    @CsvSource({
            "/login,           https://shop.vn,          https://shop.vn/login",
            "/login,           https://shop.vn/,         https://shop.vn/login",
            "/login?next=/a,   https://shop.vn/app/,     https://shop.vn/app/login?next=/a",
            "' /login ',       ' https://shop.vn ',      https://shop.vn/login",
            "https://a.com/x,  https://shop.vn,          https://a.com/x",
            "/login,           '',                       /login",
            "/login,           shop.vn,                  /login",
            "/login,           'data:text/html,x',       /login",
    })
    void resolvesRelativeUrlAgainstHttpBaseUrl(String url, String baseUrl, String expected) {
        assertThat(StepValidator.resolveUrl(url, baseUrl)).isEqualTo(expected);
    }

    @Test
    void acceptsRelativeUrlWhenProjectHasBaseUrl() {
        assertThatCode(() -> validator.validate(1, navigate("/login"), "https://shop.vn")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"shop.vn", "data:text/html,x"})
    void rejectsRelativeUrlWithoutHttpBaseUrl(String baseUrl) {
        assertThatThrownBy(() -> validator.validate(2, navigate("/login"), baseUrl))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Step 2 (NAVIGATE): relative URL needs the project's Base URL (http:// or https://)");
    }

    @Test
    void stepsWithoutProjectRejectRelativeUrl() {
        assertThatThrownBy(() -> validator.validate(1, navigate("/login")))
                .hasMessageContaining("relative URL needs the project's Base URL");
    }
}
