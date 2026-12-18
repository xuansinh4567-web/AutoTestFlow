package com.autotestflow.report;

import com.autotestflow.entity.TestCase;
import com.autotestflow.entity.TestRun;
import com.autotestflow.entity.TestRunLog;
import com.autotestflow.exception.ResourceNotFoundException;
import com.autotestflow.repository.TestRunRepository;
import com.autotestflow.selenium.ScreenshotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * Sinh báo cáo cho một TestRun từ template Thymeleaf {@code templates/report/run-report.html}.
 * Screenshot được nhúng base64 → file HTML tự chứa, gửi qua email / đính kèm ticket vẫn xem được ảnh.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final TestRunRepository runRepository;
    private final ScreenshotService screenshotService;
    private final TemplateEngine templateEngine;
    private final PdfRenderer pdfRenderer;

    @Transactional(readOnly = true)
    public String renderRunHtml(Long runId) {
        TestRun run = runRepository.findWithLogsById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("TestRun", runId));
        TestCase tc = run.getTestCase();

        Context ctx = new Context();
        ctx.setVariable("run", run);
        ctx.setVariable("caseName", tc.getName());
        ctx.setVariable("suiteName", tc.getSuite().getName());
        ctx.setVariable("projectName", tc.getSuite().getProject().getName());
        ctx.setVariable("startedAt", fmt(run.getStartedAt()));
        ctx.setVariable("finishedAt", fmt(run.getFinishedAt()));
        ctx.setVariable("generatedAt", fmt(LocalDateTime.now()));
        ctx.setVariable("duration", formatDuration(run.getDurationMs()));
        ctx.setVariable("logs", run.getLogs().stream().map(this::toRow).toList());
        return templateEngine.process("report/run-report", ctx);
    }

    /** Cần @Transactional riêng: gọi this.renderRunHtml() không đi qua proxy nên không mở transaction. */
    @Transactional(readOnly = true)
    public byte[] renderRunPdf(Long runId) {
        return pdfRenderer.render(renderRunHtml(runId));
    }

    private LogRow toRow(TestRunLog l) {
        return new LogRow(l.getStepOrder(), l.getAction().name(), l.getStatus().name(), l.getMessage(),
                formatDuration(l.getDurationMs()), embedScreenshot(l.getScreenshotPath()));
    }

    private String embedScreenshot(String relativePath) {
        if (relativePath == null) return null;
        try {
            Path p = screenshotService.resolve(relativePath);
            if (!Files.exists(p)) return null;
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(p));
        } catch (IOException | IllegalArgumentException e) {
            log.warn("Cannot embed screenshot {}: {}", relativePath, e.getMessage());
            return null;
        }
    }

    private static String fmt(LocalDateTime t) {
        return t == null ? "—" : t.format(FMT);
    }

    static String formatDuration(Long ms) {
        if (ms == null) return "—";
        return ms < 1000 ? ms + " ms" : String.format("%.1f s", ms / 1000.0);
    }

    /** Một dòng log đã định dạng sẵn cho template. */
    public record LogRow(Integer stepOrder, String action, String status, String message,
                         String duration, String screenshot) {}
}
