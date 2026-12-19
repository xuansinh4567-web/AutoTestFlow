package com.autotestflow.selenium;

import com.autotestflow.config.SeleniumProperties;
import com.autotestflow.entity.TestStep;
import com.autotestflow.entity.enums.StepAction;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class StepExecutorTest {

    private final StepExecutor executor =
            new StepExecutor(new SeleniumProperties(true, null, 1000, 1000, 800, 600, "target/x"));
    private final WebDriver driver = mock(WebDriver.class);

    private static TestStep navigate(String url) {
        return TestStep.builder().stepOrder(1).action(StepAction.NAVIGATE).inputValue(url).build();
    }

    @Test
    void relativeUrlOpensUnderProjectBaseUrl() {
        when(driver.getCurrentUrl()).thenReturn("https://shop.vn/login");

        String message = executor.execute(driver, navigate("/login"), "https://shop.vn/");

        verify(driver).get("https://shop.vn/login");
        assertThat(message).isEqualTo("Opened https://shop.vn/login");
    }

    @Test
    void absoluteUrlIgnoresBaseUrl() {
        executor.execute(driver, navigate(" https://other.vn/a "), "https://shop.vn");
        verify(driver).get("https://other.vn/a");
    }

    /** Base URL bị xóa sau khi lưu step tương đối: step FAILED với lý do rõ ràng, không mở trang nào. */
    @Test
    void relativeUrlWithoutBaseUrlFailsTheStep() {
        assertThatThrownBy(() -> executor.execute(driver, navigate("/login"), null))
                .isInstanceOf(StepFailedException.class)
                .hasMessage("Relative URL '/login' needs the project's Base URL (http:// or https://)");
        verify(driver, never()).get(anyString());
    }

    @Test
    void localFilesAreStillBlocked() {
        assertThatThrownBy(() -> executor.execute(driver, navigate("file:///etc/passwd"), "https://shop.vn"))
                .isInstanceOf(StepFailedException.class)
                .hasMessageStartingWith("URL not allowed");
        verify(driver, never()).get(anyString());
    }
}
