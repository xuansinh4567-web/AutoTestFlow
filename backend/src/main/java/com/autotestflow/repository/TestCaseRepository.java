package com.autotestflow.repository;

import com.autotestflow.entity.TestCase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {
    List<TestCase> findBySuiteIdOrderByIdAsc(Long suiteId);

    @EntityGraph(attributePaths = "steps")
    Optional<TestCase> findWithStepsById(Long id);
}
