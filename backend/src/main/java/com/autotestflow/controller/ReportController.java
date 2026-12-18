package com.autotestflow.controller;

import com.autotestflow.report.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/runs/{runId}")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    /** Báo cáo HTML tự chứa (ảnh nhúng base64), mở trực tiếp trên trình duyệt. */
    @GetMapping(value = "/report.html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> html(@PathVariable Long runId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"run-" + runId + ".html\"")
                .contentType(new MediaType(MediaType.TEXT_HTML, java.nio.charset.StandardCharsets.UTF_8))
                .body(reportService.renderRunHtml(runId));
    }

    /** Cùng nội dung với bản HTML, render sang PDF (A4) để tải về. */
    @GetMapping(value = "/report.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable Long runId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"autotestflow-run-" + runId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(reportService.renderRunPdf(runId));
    }
}
