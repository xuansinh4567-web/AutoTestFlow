package com.autotestflow.service;

import com.autotestflow.entity.enums.RunStatus;
import com.autotestflow.exception.BadRequestException;
import com.autotestflow.repository.TestRunRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Chặn xóa test case / suite / project khi còn run đang chờ hoặc đang chạy: xóa giữa chừng làm
 * executor ghi log vào run không còn tồn tại (lỗi khóa ngoại). Cùng quy tắc với xóa 1 run đang chạy.
 */
@Component
@RequiredArgsConstructor
public class RunDeletionGuard {

    private static final List<RunStatus> ACTIVE = List.of(RunStatus.PENDING, RunStatus.RUNNING);

    private final TestRunRepository runRepository;

    public void checkCase(Long caseId) {
        reject(runRepository.existsByTestCaseIdAndStatusIn(caseId, ACTIVE), "test case", caseId);
    }

    public void checkSuite(Long suiteId) {
        reject(runRepository.existsByTestCaseSuiteIdAndStatusIn(suiteId, ACTIVE), "test suite", suiteId);
    }

    public void checkProject(Long projectId) {
        reject(runRepository.existsByTestCaseSuiteProjectIdAndStatusIn(projectId, ACTIVE), "project", projectId);
    }

    private static void reject(boolean active, String what, Long id) {
        if (active) {
            throw new BadRequestException("Cannot delete " + what + " " + id
                    + " while a run is in progress. Wait for it to finish, then try again.");
        }
    }
}
