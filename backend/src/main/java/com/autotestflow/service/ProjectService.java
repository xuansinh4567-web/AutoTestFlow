package com.autotestflow.service;

import com.autotestflow.dto.request.ProjectRequest;
import com.autotestflow.dto.response.ProjectResponse;
import com.autotestflow.entity.Project;
import com.autotestflow.exception.BadRequestException;
import com.autotestflow.exception.ResourceNotFoundException;
import com.autotestflow.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final RunDeletionGuard runDeletionGuard;

    public List<ProjectResponse> findAll() {
        return projectRepository.findAll().stream().map(DtoMapper::toResponse).toList();
    }

    public ProjectResponse findById(Long id) {
        return DtoMapper.toResponse(getEntity(id));
    }

    @Transactional
    public ProjectResponse create(ProjectRequest req) {
        if (projectRepository.existsByNameIgnoreCase(req.name())) {
            throw new BadRequestException("Project name '" + req.name() + "' already exists");
        }
        Project p = Project.builder()
                .name(req.name().trim())
                .description(req.description())
                .baseUrl(req.baseUrl())
                .build();
        return DtoMapper.toResponse(projectRepository.save(p));
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectRequest req) {
        Project p = getEntity(id);
        if (!p.getName().equalsIgnoreCase(req.name()) && projectRepository.existsByNameIgnoreCase(req.name())) {
            throw new BadRequestException("Project name '" + req.name() + "' already exists");
        }
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setBaseUrl(req.baseUrl());
        return DtoMapper.toResponse(p);
    }

    @Transactional
    public void delete(Long id) {
        Project entity = getEntity(id);
        runDeletionGuard.beforeDeleteProject(id);
        projectRepository.delete(entity);
    }

    Project getEntity(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id));
    }
}
