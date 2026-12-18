package com.autotestflow.service;

import com.autotestflow.dto.response.StatsResponse;
import com.autotestflow.dto.response.TestRunResponse;
import com.autotestflow.entity.TestCase;
import com.autotestflow.entity.TestRun;
import com.autotestflow.entity.TestRunLog;
import com.autotestflow.entity.enums.RunStatus;
import com.autotestflow.exception.BadRequestException;
import com.autotestflow.exception.ResourceNotFoundException;
import com.autotestflow.repository.TestCaseRepository;
import com.autotestflow.repository.TestRunLogRepository;
import com.autotestflow.repository.TestRunRepository;
import com.autotestflow.selenium.ScreenshotService;
import com.autotestflow.selenium.TestRunExecutor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TestRunService {

    private final TestRunRepository runRepository;
    private final TestRunLogRepository logRepository;
    private final TestCaseRepository caseRepository;
    private final TestRunExecutor executor;
    private final ScreenshotService screenshotService;

    /**
     * KHÔNG đặt @Transactional ở đây: bản ghi run phải được commit trước khi job async đọc nó,
     * nếu không thread nền có thể không thấy run (race condition).
     */
    public TestRunResponse trigger(Long caseId) {
        TestCase testCase = caseRepository.findWithStepsById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("TestCase", caseId));
        if (testCase.getSteps().isEmpty()) {
            throw new BadRequestException("TestCase " + caseId + " has no steps");
        }
        TestRun run = runRepository.save(TestRun.builder()
                .testCase(testCase)
                .status(RunStatus.PENDING)
                .totalSteps(testCase.getSteps().size())
                .build());
        executor.execute(run.getId());
        return DtoMapper.toResponse(run, false);
    }

    @Transactional(readOnly = true)
    public TestRunResponse findById(Long id) {
        return DtoMapper.toResponse(runRepository.findWithLogsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestRun", id)), true);
    }

    @Transactional(readOnly = true)
    public List<TestRunResponse> findByCase(Long caseId) {
        if (!caseRepository.existsById(caseId)) throw new ResourceNotFoundException("TestCase", caseId);
        return runRepository.findByTestCaseIdOrderByIdDesc(caseId).stream()
                .map(r -> DtoMapper.toResponse(r, false)).toList();
    }

    @Transactional(readOnly = true)
    public List<TestRunResponse> findRecent(int limit) {
        int size = Math.min(Math.max(limit, 1), 100);
        return runRepository.findAllByOrderByIdDesc(PageRequest.of(0, size)).stream()
                .map(r -> DtoMapper.toResponse(r, false)).toList();
    }

    @Transactional(readOnly = true)
    public Path screenshotPath(Long runId, Long logId) {
        TestRunLog log = logRepository.findByIdAndTestRunId(logId, runId)
                .orElseThrow(() -> new ResourceNotFoundException("TestRunLog", logId));
        if (log.getScreenshotPath() == null) throw new ResourceNotFoundException("Screenshot of log", logId);
        Path path = screenshotService.resolve(log.getScreenshotPath());
        if (!Files.exists(path)) throw new ResourceNotFoundException("Screenshot file of log", logId);
        return path;
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        long passed = runRepository.countByStatus(RunStatus.PASSED);
        long failed = runRepository.countByStatus(RunStatus.FAILED);
        long error = runRepository.countByStatus(RunStatus.ERROR);
        long running = runRepository.countByStatus(RunStatus.RUNNING);
        long pending = runRepository.countByStatus(RunStatus.PENDING);
        long finished = passed + failed + error;
        double passRate = finished == 0 ? 0 : Math.round(passed * 1000.0 / finished) / 10.0;
        return new StatsResponse(finished + running + pending, passed, failed, error, running, pending, passRate);
    }

    @Transactional
    public void delete(Long runId) {
        TestRun run = runRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("TestRun", runId));
        if (!run.getStatus().isFinished()) throw new BadRequestException("Cannot delete a run in progress");
        runRepository.delete(run);
        screenshotService.deleteRunFolder(runId);
    }
}
