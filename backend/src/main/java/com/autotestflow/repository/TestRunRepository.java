package com.autotestflow.repository;

import com.autotestflow.entity.TestRun;
import com.autotestflow.entity.enums.RunStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestRunRepository extends JpaRepository<TestRun, Long> {

    @EntityGraph(attributePaths = "testCase")
    List<TestRun> findByTestCaseIdOrderByIdDesc(Long testCaseId);

    @EntityGraph(attributePaths = "testCase")
    List<TestRun> findAllByOrderByIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"testCase", "logs"})
    Optional<TestRun> findWithLogsById(Long id);

    long countByStatus(RunStatus status);
}
