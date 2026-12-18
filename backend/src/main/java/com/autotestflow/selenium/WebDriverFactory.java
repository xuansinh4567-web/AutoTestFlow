package com.autotestflow.selenium;

import com.autotestflow.config.SeleniumProperties;
import com.autotestflow.config.WindowsSocketFix;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.springframework.stereotype.Component;

import java.net.MalformedURLException;
import java.net.URI;
import java.time.Duration;

/**
 * Tạo WebDriver mới cho mỗi test run (không chia sẻ giữa các thread).
 * - Local: ChromeDriver, Selenium Manager tự tải driver khớp với Chrome đã cài.
 * - Remote (Docker): RemoteWebDriver tới selenium/standalone-chrome.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebDriverFactory {

    static {
        WindowsSocketFix.apply(); // cũng cần khi chạy test (không đi qua main)
    }

    private final SeleniumProperties props;

    public WebDriver create() {
        ChromeOptions options = new ChromeOptions();
        if (props.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments(
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--disable-gpu",
                "--disable-extensions",
                "--remote-allow-origins=*");

        WebDriver driver;
        if (props.isRemote()) {
            log.debug("Creating RemoteWebDriver at {}", props.remoteUrl());
            try {
                driver = new RemoteWebDriver(URI.create(props.remoteUrl()).toURL(), options);
            } catch (MalformedURLException e) {
                throw new IllegalStateException("Invalid app.selenium.remote-url: " + props.remoteUrl(), e);
            }
        } else {
            driver = new ChromeDriver(options);
        }
        driver.manage().window().setSize(new Dimension(props.windowWidth(), props.windowHeight()));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofMillis(props.pageLoadTimeoutMs()));
        return driver;
    }
}
