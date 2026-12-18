package com.autotestflow.controller;

import com.autotestflow.dto.request.TestSuiteRequest;
import com.autotestflow.dto.response.TestSuiteResponse;
import com.autotestflow.service.TestSuiteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TestSuiteController {

    private final TestSuiteService suiteService;

    @GetMapping("/projects/{projectId}/suites")
    public List<TestSuiteResponse> list(@PathVariable Long projectId) {
        return suiteService.findByProject(projectId);
    }

    @PostMapping("/projects/{projectId}/suites")
    @ResponseStatus(HttpStatus.CREATED)
    public TestSuiteResponse create(@PathVariable Long projectId, @Valid @RequestBody TestSuiteRequest req) {
        return suiteService.create(projectId, req);
    }

    @GetMapping("/suites/{id}")
    public TestSuiteResponse get(@PathVariable Long id) {
        return suiteService.findById(id);
    }

    @PutMapping("/suites/{id}")
    public TestSuiteResponse update(@PathVariable Long id, @Valid @RequestBody TestSuiteRequest req) {
        return suiteService.update(id, req);
    }

    @DeleteMapping("/suites/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        suiteService.delete(id);
    }
}
