package com.autotestflow.service;

import com.autotestflow.dto.request.TestSuiteRequest;
import com.autotestflow.dto.response.TestSuiteResponse;
import com.autotestflow.entity.Project;
import com.autotestflow.entity.TestSuite;
import com.autotestflow.exception.ResourceNotFoundException;
import com.autotestflow.repository.TestSuiteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TestSuiteService {

    private final TestSuiteRepository suiteRepository;
    private final ProjectService projectService;
    private final RunDeletionGuard runDeletionGuard;

    public List<TestSuiteResponse> findByProject(Long projectId) {
        projectService.getEntity(projectId);
        return suiteRepository.findByProjectIdOrderByIdAsc(projectId).stream()
                .map(DtoMapper::toResponse).toList();
    }

    public TestSuiteResponse findById(Long id) {
        return DtoMapper.toResponse(getEntity(id));
    }

    @Transactional
    public TestSuiteResponse create(Long projectId, TestSuiteRequest req) {
        Project project = projectService.getEntity(projectId);
        TestSuite suite = TestSuite.builder()
                .project(project)
                .name(req.name().trim())
                .description(req.description())
                .build();
        return DtoMapper.toResponse(suiteRepository.save(suite));
    }

    @Transactional
    public TestSuiteResponse update(Long id, TestSuiteRequest req) {
        TestSuite s = getEntity(id);
        s.setName(req.name().trim());
        s.setDescription(req.description());
        return DtoMapper.toResponse(s);
    }

    @Transactional
    public void delete(Long id) {
        TestSuite entity = getEntity(id);
        runDeletionGuard.beforeDeleteSuite(id);
        suiteRepository.delete(entity);
    }

    TestSuite getEntity(Long id) {
        return suiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestSuite", id));
    }
}
