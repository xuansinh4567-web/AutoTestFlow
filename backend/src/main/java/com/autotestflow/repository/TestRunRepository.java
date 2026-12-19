package com.autotestflow.repository;

import com.autotestflow.entity.TestRun;
import com.autotestflow.entity.enums.RunStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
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

    boolean existsByTestCaseIdAndStatusIn(Long caseId, Collection<RunStatus> statuses);

    boolean existsByTestCaseSuiteIdAndStatusIn(Long suiteId, Collection<RunStatus> statuses);

    boolean existsByTestCaseSuiteProjectIdAndStatusIn(Long projectId, Collection<RunStatus> statuses);

    /** Base URL của project chứa run — executor chạy ngoài transaction nên không đi qua quan hệ lazy được. */
    @Query("select r.testCase.suite.project.baseUrl from TestRun r where r.id = :id")
    String findProjectBaseUrl(@Param("id") Long runId);

    @Query("select r.id from TestRun r where r.testCase.id = :id")
    List<Long> findIdsByCaseId(@Param("id") Long caseId);

    @Query("select r.id from TestRun r where r.testCase.suite.id = :id")
    List<Long> findIdsBySuiteId(@Param("id") Long suiteId);

    @Query("select r.id from TestRun r where r.testCase.suite.project.id = :id")
    List<Long> findIdsByProjectId(@Param("id") Long projectId);

    @Query("select avg(r.durationMs) from TestRun r where r.status in :statuses")
    Double averageDuration(@Param("statuses") List<RunStatus> statuses);

    /** Chỉ lấy 2 cột cần thiết; gom nhóm theo ngày ở Java để không phụ thuộc hàm date của từng DB. */
    @Query("select r.createdAt as createdAt, r.status as status from TestRun r where r.createdAt >= :from")
    List<RunStatusAt> findStatusesSince(@Param("from") LocalDateTime from);

    @Query("""
            select r.testCase.id as testCaseId, r.testCase.name as testCaseName, count(r) as totalRuns,
                   sum(case when r.status in :failed then 1 else 0 end) as failedRuns
            from TestRun r
            where r.status in :finished
            group by r.testCase.id, r.testCase.name
            having sum(case when r.status in :failed then 1 else 0 end) > 0
            order by sum(case when r.status in :failed then 1 else 0 end) desc, count(r) desc
            """)
    List<CaseFailureCount> findTopFailing(@Param("failed") List<RunStatus> failed,
                                          @Param("finished") List<RunStatus> finished,
                                          Pageable pageable);

    interface RunStatusAt {
        LocalDateTime getCreatedAt();

        RunStatus getStatus();
    }

    interface CaseFailureCount {
        Long getTestCaseId();

        String getTestCaseName();

        Long getTotalRuns();

        Long getFailedRuns();
    }
}
