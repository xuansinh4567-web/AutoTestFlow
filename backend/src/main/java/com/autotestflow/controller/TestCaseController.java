package com.autotestflow.controller;

import com.autotestflow.dto.request.TestCaseRequest;
import com.autotestflow.dto.response.TestCaseResponse;
import com.autotestflow.service.TestCaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TestCaseController {

    private final TestCaseService caseService;

    @GetMapping("/suites/{suiteId}/cases")
    public List<TestCaseResponse> list(@PathVariable Long suiteId) {
        return caseService.findBySuite(suiteId);
    }

    @PostMapping("/suites/{suiteId}/cases")
    @ResponseStatus(HttpStatus.CREATED)
    public TestCaseResponse create(@PathVariable Long suiteId, @Valid @RequestBody TestCaseRequest req) {
        return caseService.create(suiteId, req);
    }

    @GetMapping("/cases/{id}")
    public TestCaseResponse get(@PathVariable Long id) {
        return caseService.findById(id);
    }

    @PutMapping("/cases/{id}")
    public TestCaseResponse update(@PathVariable Long id, @Valid @RequestBody TestCaseRequest req) {
        return caseService.update(id, req);
    }

    @DeleteMapping("/cases/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        caseService.delete(id);
    }
}
