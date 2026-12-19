package com.autotestflow.service;

import com.autotestflow.entity.enums.RunStatus;
import com.autotestflow.exception.BadRequestException;
import com.autotestflow.repository.TestRunRepository;
import com.autotestflow.selenium.ScreenshotService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Gọi trước khi xóa test case / suite / project:
 * <ul>
 *   <li>Chặn xóa khi còn run đang chờ hoặc đang chạy: xóa giữa chừng làm executor ghi log vào run không
 *       còn tồn tại (lỗi khóa ngoại). Cùng quy tắc với xóa 1 run đang chạy.</li>
 *   <li>Hẹn xóa thư mục screenshot của các run bên trong sau khi transaction commit, để không để lại rác.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class RunDeletionGuard {

    private static final List<RunStatus> ACTIVE = List.of(RunStatus.PENDING, RunStatus.RUNNING);

    private final TestRunRepository runRepository;
    private final ScreenshotService screenshotService;

    public void beforeDeleteCase(Long caseId) {
        reject(runRepository.existsByTestCaseIdAndStatusIn(caseId, ACTIVE), "test case", caseId);
        screenshotService.deleteRunFoldersAfterCommit(runRepository.findIdsByCaseId(caseId));
    }

    public void beforeDeleteSuite(Long suiteId) {
        reject(runRepository.existsByTestCaseSuiteIdAndStatusIn(suiteId, ACTIVE), "test suite", suiteId);
        screenshotService.deleteRunFoldersAfterCommit(runRepository.findIdsBySuiteId(suiteId));
    }

    public void beforeDeleteProject(Long projectId) {
        reject(runRepository.existsByTestCaseSuiteProjectIdAndStatusIn(projectId, ACTIVE), "project", projectId);
        screenshotService.deleteRunFoldersAfterCommit(runRepository.findIdsByProjectId(projectId));
    }

    private static void reject(boolean active, String what, Long id) {
        if (active) {
            throw new BadRequestException("Cannot delete " + what + " " + id
                    + " while a run is in progress. Wait for it to finish, then try again.");
        }
    }
}
