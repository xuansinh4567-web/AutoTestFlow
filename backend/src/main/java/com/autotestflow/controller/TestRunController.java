package com.autotestflow.controller;

import com.autotestflow.dto.response.TestRunResponse;
import com.autotestflow.service.TestRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TestRunController {

    private final TestRunService runService;

    /** Tạo run và trả về ngay (202) — Selenium chạy ở background. */
    @PostMapping("/cases/{caseId}/runs")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public TestRunResponse trigger(@PathVariable Long caseId) {
        return runService.trigger(caseId);
    }

    /** Chạy toàn bộ test case trong suite (mỗi case một run, xếp hàng vào thread pool). */
    @PostMapping("/suites/{suiteId}/runs")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public List<TestRunResponse> triggerSuite(@PathVariable Long suiteId) {
        return runService.triggerSuite(suiteId);
    }

    @GetMapping("/cases/{caseId}/runs")
    public List<TestRunResponse> byCase(@PathVariable Long caseId) {
        return runService.findByCase(caseId);
    }

    @GetMapping("/runs")
    public List<TestRunResponse> recent(@RequestParam(defaultValue = "20") int limit) {
        return runService.findRecent(limit);
    }

    @GetMapping("/runs/{id}")
    public TestRunResponse get(@PathVariable Long id) {
        return runService.findById(id);
    }

    @DeleteMapping("/runs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        runService.delete(id);
    }

    @GetMapping("/runs/{runId}/logs/{logId}/screenshot")
    public ResponseEntity<Resource> screenshot(@PathVariable Long runId, @PathVariable Long logId) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(new FileSystemResource(runService.screenshotPath(runId, logId)));
    }
}
