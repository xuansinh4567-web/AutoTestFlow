package com.autotestflow.selenium;

import com.autotestflow.config.SeleniumProperties;
import com.autotestflow.entity.TestStep;
import com.autotestflow.entity.enums.LocatorType;
import com.autotestflow.service.StepValidator;
import lombok.RequiredArgsConstructor;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Thực thi 1 step trên WebDriver. Trả về message mô tả kết quả, ném StepFailedException nếu fail. */
@Component
@RequiredArgsConstructor
public class StepExecutor {

    private final SeleniumProperties props;

    /** @param baseUrl Base URL của project, dùng cho NAVIGATE tới đường dẫn tương đối như "/login" (có thể null). */
    public String execute(WebDriver driver, TestStep step, String baseUrl) {
        try {
            return switch (step.getAction()) {
                case NAVIGATE -> {
                    String url = StepValidator.resolveUrl(step.getInputValue(), baseUrl);
                    // Chặn lại cả lúc chạy: step lưu từ trước khi có validate vẫn có thể là file://,
                    // và Base URL của project có thể đã bị xóa sau khi lưu step tương đối
                    if (!StepValidator.isAllowedUrl(url)) {
                        throw new StepFailedException(StepValidator.isRelativeUrl(url)
                                ? "Relative URL '" + url + "' needs the project's Base URL (http:// or https://)"
                                : "URL not allowed (only http, https, data): " + url);
                    }
                    driver.get(url);
                    yield "Opened " + driver.getCurrentUrl();
                }
                case CLICK -> {
                    wait(driver, step).until(ExpectedConditions.elementToBeClickable(by(step))).click();
                    yield "Clicked " + describe(step);
                }
                case TYPE -> {
                    WebElement el = waitVisible(driver, step);
                    el.clear();
                    el.sendKeys(step.getInputValue());
                    yield "Typed into " + describe(step);
                }
                case CLEAR -> {
                    waitVisible(driver, step).clear();
                    yield "Cleared " + describe(step);
                }
                case ASSERT_VISIBLE -> {
                    waitVisible(driver, step);
                    yield describe(step) + " is visible";
                }
                case ASSERT_TEXT -> assertText(driver, step);
                case ASSERT_TITLE -> {
                    String expected = step.getExpectedValue();
                    try {
                        wait(driver, step).until(ExpectedConditions.titleContains(expected));
                    } catch (TimeoutException e) {
                        throw new StepFailedException("Expected title to contain '" + expected
                                + "' but was '" + driver.getTitle() + "'");
                    }
                    yield "Title '" + driver.getTitle() + "' contains '" + expected + "'";
                }
                case ASSERT_URL -> {
                    String expected = step.getExpectedValue();
                    try {
                        wait(driver, step).until(ExpectedConditions.urlContains(expected));
                    } catch (TimeoutException e) {
                        throw new StepFailedException("Expected URL to contain '" + expected
                                + "' but was '" + driver.getCurrentUrl() + "'");
                    }
                    yield "URL contains '" + expected + "'";
                }
                case WAIT -> {
                    if (step.getLocatorType() != null) {
                        waitVisible(driver, step);
                        yield "Waited for " + describe(step);
                    }
                    Thread.sleep(step.getTimeoutMs());
                    yield "Waited " + step.getTimeoutMs() + " ms";
                }
                case SCREENSHOT -> "Screenshot captured";
            };
        } catch (StepFailedException e) {
            throw e;
        } catch (TimeoutException e) {
            throw new StepFailedException("Timed out waiting for " + describe(step), e);
        } catch (NoSuchElementException | StaleElementReferenceException | ElementNotInteractableException e) {
            throw new StepFailedException(firstLine(e.getMessage()), e);
        // Các lỗi dưới đây do kịch bản test viết sai, không phải hạ tầng hỏng → step FAILED (có screenshot)
        } catch (InvalidSelectorException e) {
            throw new StepFailedException("Invalid locator " + describe(step) + ": " + firstLine(e.getMessage()), e);
        } catch (InvalidElementStateException e) {
            throw new StepFailedException("Cannot " + step.getAction().name().toLowerCase() + " " + describe(step)
                    + " (element does not accept this action): " + firstLine(e.getMessage()), e);
        } catch (InvalidArgumentException e) {
            throw new StepFailedException("Invalid input for " + step.getAction() + ": " + firstLine(e.getMessage()), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StepFailedException("Interrupted", e);
        }
    }

    private String assertText(WebDriver driver, TestStep step) {
        String expected = step.getExpectedValue();
        By by = by(step);
        try {
            wait(driver, step).until(ExpectedConditions.textToBePresentInElementLocated(by, expected));
            return describe(step) + " contains '" + expected + "'";
        } catch (TimeoutException e) {
            String actual;
            try {
                actual = driver.findElement(by).getText();
            } catch (NoSuchElementException ex) {
                throw new StepFailedException("Element not found: " + describe(step));
            }
            throw new StepFailedException("Expected text to contain '" + expected + "' but was '"
                    + truncate(actual, 300) + "'");
        }
    }

    private WebElement waitVisible(WebDriver driver, TestStep step) {
        return wait(driver, step).until(ExpectedConditions.visibilityOfElementLocated(by(step)));
    }

    private WebDriverWait wait(WebDriver driver, TestStep step) {
        int timeout = step.getTimeoutMs() != null && step.getAction() != com.autotestflow.entity.enums.StepAction.WAIT
                ? step.getTimeoutMs()
                : props.defaultTimeoutMs();
        return new WebDriverWait(driver, Duration.ofMillis(timeout));
    }

    static By by(TestStep step) {
        LocatorType type = step.getLocatorType();
        String value = step.getLocatorValue();
        if (type == null || value == null) {
            throw new StepFailedException("Locator is required for " + step.getAction());
        }
        return switch (type) {
            case CSS -> By.cssSelector(value);
            case XPATH -> By.xpath(value);
            case ID -> By.id(value);
            case NAME -> By.name(value);
            case LINK_TEXT -> By.linkText(value);
        };
    }

    private static String describe(TestStep step) {
        return step.getLocatorType() == null ? "page" : step.getLocatorType() + "=" + step.getLocatorValue();
    }

    private static String firstLine(String s) {
        if (s == null) return "Unknown error";
        int idx = s.indexOf('\n');
        return idx > 0 ? s.substring(0, idx) : s;
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
