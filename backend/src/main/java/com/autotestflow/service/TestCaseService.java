package com.autotestflow.service;

import com.autotestflow.dto.request.TestCaseRequest;
import com.autotestflow.dto.request.TestStepRequest;
import com.autotestflow.dto.response.TestCaseResponse;
import com.autotestflow.entity.TestCase;
import com.autotestflow.entity.TestStep;
import com.autotestflow.exception.ResourceNotFoundException;
import com.autotestflow.repository.TestCaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TestCaseService {

    private final TestCaseRepository caseRepository;
    private final TestSuiteService suiteService;
    private final StepValidator stepValidator;
    private final RunDeletionGuard runDeletionGuard;

    public List<TestCaseResponse> findBySuite(Long suiteId) {
        suiteService.getEntity(suiteId);
        return caseRepository.findBySuiteIdOrderByIdAsc(suiteId).stream()
                .map(c -> DtoMapper.toResponse(c, false)).toList();
    }

    public TestCaseResponse findById(Long id) {
        return DtoMapper.toResponse(getEntityWithSteps(id), true);
    }

    @Transactional
    public TestCaseResponse create(Long suiteId, TestCaseRequest req) {
        TestCase tc = TestCase.builder()
                .suite(suiteService.getEntity(suiteId))
                .name(req.name().trim())
                .description(req.description())
                .startUrl(req.startUrl())
                .build();
        tc.replaceSteps(toSteps(req.steps()));
        return DtoMapper.toResponse(caseRepository.save(tc), true);
    }

    /** Cập nhật thông tin và thay thế toàn bộ danh sách steps (đơn giản hơn diff từng step). */
    @Transactional
    public TestCaseResponse update(Long id, TestCaseRequest req) {
        TestCase tc = getEntityWithSteps(id);
        tc.setName(req.name().trim());
        tc.setDescription(req.description());
        tc.setStartUrl(req.startUrl());
        tc.replaceSteps(toSteps(req.steps()));
        caseRepository.flush();
        return DtoMapper.toResponse(tc, true);
    }

    @Transactional
    public void delete(Long id) {
        TestCase entity = getEntityWithSteps(id);
        runDeletionGuard.beforeDeleteCase(id);
        caseRepository.delete(entity);
    }

    TestCase getEntityWithSteps(Long id) {
        return caseRepository.findWithStepsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestCase", id));
    }

    private List<TestStep> toSteps(List<TestStepRequest> reqs) {
        if (reqs == null) return List.of();
        for (int i = 0; i < reqs.size(); i++) {
            stepValidator.validate(i + 1, reqs.get(i));
        }
        return reqs.stream().map(DtoMapper::toEntity).toList();
    }
}
