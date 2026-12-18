package com.autotestflow.repository;

import com.autotestflow.entity.TestRunLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TestRunLogRepository extends JpaRepository<TestRunLog, Long> {
    Optional<TestRunLog> findByIdAndTestRunId(Long id, Long testRunId);
}
