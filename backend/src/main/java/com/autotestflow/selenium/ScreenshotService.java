package com.autotestflow.selenium;

import com.autotestflow.config.SeleniumProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScreenshotService {

    private final SeleniumProperties props;

    /**
     * Chụp màn hình và lưu vào {screenshot-dir}/{runId}/step-{order}.png.
     *
     * @return đường dẫn tương đối (lưu DB), hoặc null nếu chụp thất bại
     */
    public String capture(WebDriver driver, Long runId, int stepOrder) {
        try {
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            String relative = runId + "/step-" + stepOrder + ".png";
            Path target = resolve(relative);
            Files.createDirectories(target.getParent());
            Files.write(target, png);
            return relative;
        } catch (Exception e) {
            log.warn("Could not capture screenshot for run {} step {}: {}", runId, stepOrder, e.getMessage());
            return null;
        }
    }

    public Path resolve(String relativePath) {
        Path base = Path.of(props.screenshotDir()).toAbsolutePath().normalize();
        Path resolved = base.resolve(relativePath).normalize();
        if (!resolved.startsWith(base)) {
            throw new IllegalArgumentException("Invalid screenshot path");
        }
        return resolved;
    }

    public void deleteRunFolder(Long runId) {
        try {
            Path dir = resolve(String.valueOf(runId));
            if (Files.exists(dir)) {
                try (var files = Files.walk(dir)) {
                    files.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
                }
            }
        } catch (IOException e) {
            log.warn("Could not delete screenshots of run {}", runId, e);
        }
    }
}
