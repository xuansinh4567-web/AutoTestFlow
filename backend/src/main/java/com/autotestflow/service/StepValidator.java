package com.autotestflow.service;

import com.autotestflow.dto.request.TestStepRequest;
import com.autotestflow.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/** Kiểm tra các trường bắt buộc theo từng loại action, báo lỗi sớm thay vì để Selenium fail. */
@Component
public class StepValidator {

    /**
     * Scheme được phép cho NAVIGATE. Không cho file:// (đọc file trên máy chạy Chrome),
     * javascript:, chrome:// ... — data: được giữ cho trang demo offline, nó không truy cập được file.
     */
    private static final Pattern ALLOWED_URL = Pattern.compile("^(https?://\\S+|data:.+)$", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern HTTP_URL = Pattern.compile("^https?://\\S+$", Pattern.CASE_INSENSITIVE);

    public static boolean isAllowedUrl(String url) {
        return url != null && ALLOWED_URL.matcher(url.strip()).matches();
    }

    /** URL bắt đầu bằng "/" là đường dẫn tương đối, được nối sau Base URL của project. */
    public static boolean isRelativeUrl(String url) {
        return url != null && url.strip().startsWith("/");
    }

    /**
     * URL thật sẽ mở: "/login" với Base URL "https://shop.vn/" → "https://shop.vn/login".
     * Nối chuỗi (không dùng URI.resolve) để Base URL có path như "https://shop.vn/app" vẫn giữ "/app".
     * Base URL trống hoặc không phải http(s) thì trả nguyên "/login" → isAllowedUrl từ chối.
     */
    public static String resolveUrl(String url, String baseUrl) {
        if (url == null) return null;
        String u = url.strip();
        if (isRelativeUrl(u) && baseUrl != null && HTTP_URL.matcher(baseUrl.strip()).matches()) {
            return baseUrl.strip().replaceAll("/+$", "") + u;
        }
        return u;
    }

    /** Validate khi không biết project (vd. step do AI sinh): URL tương đối bị từ chối. */
    public void validate(int order, TestStepRequest s) {
        validate(order, s, null);
    }

    public void validate(int order, TestStepRequest s, String baseUrl) {
        switch (s.action()) {
            case NAVIGATE -> {
                require(order, s, isBlank(s.inputValue()), "inputValue (URL) is required");
                if (isRelativeUrl(s.inputValue())) {
                    require(order, s, baseUrl == null || !HTTP_URL.matcher(baseUrl.strip()).matches(),
                            "relative URL needs the project's Base URL (http:// or https://)");
                    require(order, s, !isAllowedUrl(resolveUrl(s.inputValue(), baseUrl)), "URL must not contain spaces");
                } else {
                    require(order, s, !isAllowedUrl(s.inputValue()),
                            "URL must start with http://, https:// or data:, or be a path like /login (relative to the project's Base URL)");
                }
            }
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
