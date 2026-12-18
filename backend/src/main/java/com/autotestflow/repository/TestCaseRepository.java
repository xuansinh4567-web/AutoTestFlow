package com.autotestflow.repository;

import com.autotestflow.entity.TestCase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {
    List<TestCase> findBySuiteIdOrderByIdAsc(Long suiteId);

    @EntityGraph(attributePaths = "steps")
    Optional<TestCase> findWithStepsById(Long id);

    @Query("select c.id from TestCase c where c.suite.id = :suiteId and size(c.steps) > 0 order by c.id")
    List<Long> findIdsWithStepsBySuiteId(@Param("suiteId") Long suiteId);
}
