package com.autotestflow.selenium;

import com.autotestflow.config.AsyncConfig;
import com.autotestflow.entity.TestRun;
import com.autotestflow.entity.TestRunLog;
import com.autotestflow.entity.TestStep;
import com.autotestflow.entity.enums.RunStatus;
import com.autotestflow.entity.enums.StepAction;
import com.autotestflow.entity.enums.StepStatus;
import com.autotestflow.repository.TestRunLogRepository;
import com.autotestflow.repository.TestRunRepository;
import com.autotestflow.repository.TestStepRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.WebDriver;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Chạy một TestRun trên background thread (pool "testRunExecutor").
 * Mỗi lệnh save() của repository là một transaction ngắn → FE poll thấy tiến độ theo thời gian thực.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TestRunExecutor {

    private final TestRunRepository runRepository;
    private final TestRunLogRepository logRepository;
    private final TestStepRepository stepRepository;
    private final WebDriverFactory driverFactory;
    private final StepExecutor stepExecutor;
    private final ScreenshotService screenshotService;

    @Async(AsyncConfig.TEST_RUN_EXECUTOR)
    public CompletableFuture<RunStatus> execute(Long runId) {
        TestRun run = runRepository.findById(runId).orElse(null);
        if (run == null) {
            log.warn("Run {} disappeared before execution", runId);
            return CompletableFuture.completedFuture(RunStatus.ERROR);
        }

        Long caseId = run.getTestCase().getId();
        List<TestStep> steps = stepRepository.findByTestCaseIdOrderByStepOrderAsc(caseId);
        String baseUrl = runRepository.findProjectBaseUrl(runId);
        LocalDateTime start = LocalDateTime.now();
        run.setStatus(RunStatus.RUNNING);
        run.setStartedAt(start);
        run.setTotalSteps(steps.size());
        run = runRepository.save(run);
        log.info("Run {} started: case {} with {} steps", runId, caseId, steps.size());

        RunStatus finalStatus = RunStatus.PASSED;
        String errorMessage = null;
        int passed = 0;
        WebDriver driver = null;
        TestStep current = null;

        try {
            driver = driverFactory.create();
            for (TestStep step : steps) {
                current = step;
                long t0 = System.currentTimeMillis();
                TestRunLog.TestRunLogBuilder entry = TestRunLog.builder()
                        .testRun(run)
                        .stepOrder(step.getStepOrder())
                        .action(step.getAction());
                try {
                    String message = stepExecutor.execute(driver, step, baseUrl);
                    if (step.getAction() == StepAction.SCREENSHOT) {
                        entry.screenshotPath(screenshotService.capture(driver, runId, step.getStepOrder()));
                    }
                    logRepository.save(entry.status(StepStatus.PASSED).message(message)
                            .durationMs(System.currentTimeMillis() - t0).build());
                    passed++;
                } catch (StepFailedException e) {
                    String msg = "Step " + step.getStepOrder() + " " + step.getAction() + ": " + e.getMessage();
                    logRepository.save(entry.status(StepStatus.FAILED).message(e.getMessage())
                            .screenshotPath(screenshotService.capture(driver, runId, step.getStepOrder()))
                            .durationMs(System.currentTimeMillis() - t0).build());
                    finalStatus = RunStatus.FAILED;
                    errorMessage = msg;
                    log.info("Run {} failed at {}", runId, msg);
                    break;
                } catch (RuntimeException e) {
                    // Lỗi hạ tầng giữa chừng: vẫn ghi lại step đang chạy để UI/báo cáo biết hỏng ở đâu
                    saveCrashedStep(entry, e, driver, runId, step.getStepOrder(), t0);
                    throw e;
                }
            }
        } catch (Exception e) {
            // Lỗi hạ tầng (không mở được Chrome, mất kết nối Selenium Grid...)
            log.error("Run {} errored", runId, e);
            finalStatus = RunStatus.ERROR;
            String where = current == null ? "" : "Step " + current.getStepOrder() + " " + current.getAction() + ": ";
            errorMessage = where + e.getClass().getSimpleName() + ": " + firstLine(e.getMessage());
        } finally {
            if (driver != null) {
                try {
                    driver.quit();
                } catch (Exception e) {
                    log.warn("driver.quit() failed for run {}", runId, e);
                }
            }
        }

        LocalDateTime end = LocalDateTime.now();
        run.setStatus(finalStatus);
        run.setPassedSteps(passed);
        run.setFinishedAt(end);
        run.setDurationMs(Duration.between(start, end).toMillis());
        run.setErrorMessage(truncate(errorMessage, 2000));
        try {
            runRepository.save(run);
        } catch (RuntimeException e) {
            // Không để lỗi chìm trong CompletableFuture không ai đọc
            log.warn("Run {} could not be saved (was it deleted while running?): {}", runId, e.getMessage());
            return CompletableFuture.completedFuture(RunStatus.ERROR);
        }
        log.info("Run {} finished with {} ({} / {} steps passed)", runId, finalStatus, passed, steps.size());
        return CompletableFuture.completedFuture(finalStatus);
    }

    private void saveCrashedStep(TestRunLog.TestRunLogBuilder entry, RuntimeException e, WebDriver driver,
                                 Long runId, int stepOrder, long t0) {
        try {
            logRepository.save(entry.status(StepStatus.FAILED)
                    .message(truncate(e.getClass().getSimpleName() + ": " + firstLine(e.getMessage()), 2000))
                    .screenshotPath(screenshotService.capture(driver, runId, stepOrder))
                    .durationMs(System.currentTimeMillis() - t0).build());
        } catch (RuntimeException saveError) {
            log.warn("Could not record crashed step {} of run {}: {}", stepOrder, runId, saveError.getMessage());
        }
    }

    private static String firstLine(String s) {
        if (s == null) return "";
        int idx = s.indexOf('\n');
        return idx > 0 ? s.substring(0, idx) : s;
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
