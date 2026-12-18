package com.autotestflow.service;

import com.autotestflow.dto.request.TestStepRequest;
import com.autotestflow.dto.response.*;
import com.autotestflow.entity.*;

import java.util.List;

/** Chuyển đổi Entity <-> DTO. Viết tay cho dễ đọc, dễ debug (không cần MapStruct ở MVP). */
public final class DtoMapper {

    private DtoMapper() {}

    public static ProjectResponse toResponse(Project p) {
        return new ProjectResponse(p.getId(), p.getName(), p.getDescription(), p.getBaseUrl(),
                p.getSuites().size(), p.getCreatedAt());
    }

    public static TestSuiteResponse toResponse(TestSuite s) {
        return new TestSuiteResponse(s.getId(), s.getProject().getId(), s.getName(), s.getDescription(),
                s.getTestCases().size(), s.getCreatedAt());
    }

    public static TestCaseResponse toResponse(TestCase c, boolean withSteps) {
        List<TestStepResponse> steps = withSteps
                ? c.getSteps().stream().map(DtoMapper::toResponse).toList()
                : List.of();
        return new TestCaseResponse(c.getId(), c.getSuite().getId(), c.getName(), c.getDescription(),
                c.getStartUrl(), c.getCreatedAt(), steps);
    }

    public static TestStepResponse toResponse(TestStep s) {
        return new TestStepResponse(s.getId(), s.getStepOrder(), s.getAction(), s.getLocatorType(),
                s.getLocatorValue(), s.getInputValue(), s.getExpectedValue(), s.getTimeoutMs());
    }

    public static TestRunResponse toResponse(TestRun r, boolean withLogs) {
        List<TestRunLogResponse> logs = withLogs
                ? r.getLogs().stream().map(DtoMapper::toResponse).toList()
                : List.of();
        return new TestRunResponse(r.getId(), r.getTestCase().getId(), r.getTestCase().getName(), r.getStatus(),
                r.getStartedAt(), r.getFinishedAt(), r.getDurationMs(), r.getTotalSteps(), r.getPassedSteps(),
                r.getErrorMessage(), r.getCreatedAt(), logs);
    }

    public static TestRunLogResponse toResponse(TestRunLog l) {
        return new TestRunLogResponse(l.getId(), l.getStepOrder(), l.getAction(), l.getStatus(), l.getMessage(),
                l.getDurationMs(), l.getScreenshotPath() != null, l.getCreatedAt());
    }

    public static TestStep toEntity(TestStepRequest r) {
        return TestStep.builder()
                .action(r.action())
                .locatorType(r.locatorType())
                .locatorValue(r.locatorValue())
                .inputValue(r.inputValue())
                .expectedValue(r.expectedValue())
                .timeoutMs(r.timeoutMs())
                .build();
    }
}
