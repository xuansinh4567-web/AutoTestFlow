package com.autotestflow.controller;

import com.autotestflow.entity.TestRun;
import com.autotestflow.entity.enums.RunStatus;
import com.autotestflow.repository.TestCaseRepository;
import com.autotestflow.repository.TestRunRepository;
import com.autotestflow.selenium.ScreenshotService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Xóa case/suite/project khi còn run đang chạy phải bị chặn; chạy xong thì xóa được. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DeletionApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired TestRunRepository runRepository;
    @Autowired TestCaseRepository caseRepository;
    @Autowired ScreenshotService screenshotService;

    record Tree(long projectId, long suiteId, long caseId) {}

    private long idOf(RequestBuilder req) throws Exception {
        return mapper.readTree(mvc.perform(req).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    private Tree tree() throws Exception {
        long p = idOf(post("/api/projects").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Del-" + System.nanoTime() + "\"}"));
        long s = idOf(post("/api/projects/" + p + "/suites").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"S\"}"));
        long c = idOf(post("/api/suites/" + s + "/cases").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"C\",\"steps\":[{\"action\":\"NAVIGATE\",\"inputValue\":\"https://example.com\"}]}"));
        return new Tree(p, s, c);
    }

    private TestRun saveRun(long caseId, RunStatus status) {
        return runRepository.save(TestRun.builder()
                .testCase(caseRepository.findById(caseId).orElseThrow()).status(status).build());
    }

    @Test
    void cannotDeleteWhileARunIsInProgress() throws Exception {
        Tree t = tree();
        TestRun run = saveRun(t.caseId(), RunStatus.RUNNING);

        mvc.perform(delete("/api/cases/" + t.caseId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("while a run is in progress")));
        mvc.perform(delete("/api/suites/" + t.suiteId())).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/projects/" + t.projectId())).andExpect(status().isBadRequest());
        mvc.perform(get("/api/cases/" + t.caseId())).andExpect(status().isOk());

        run.setStatus(RunStatus.PASSED);
        runRepository.save(run);
        mvc.perform(delete("/api/projects/" + t.projectId())).andExpect(status().isNoContent());
        mvc.perform(get("/api/runs/" + run.getId())).andExpect(status().isNotFound());
    }

    @Test
    void deletingRemovesScreenshotFoldersOfItsRuns() throws Exception {
        for (String scope : new String[]{"case", "suite", "project"}) {
            Tree t = tree();
            TestRun run = saveRun(t.caseId(), RunStatus.FAILED);
            Path shot = screenshotService.resolve(run.getId() + "/step-1.png");
            Files.createDirectories(shot.getParent());
            Files.write(shot, new byte[]{1, 2, 3});

            String url = switch (scope) {
                case "case" -> "/api/cases/" + t.caseId();
                case "suite" -> "/api/suites/" + t.suiteId();
                default -> "/api/projects/" + t.projectId();
            };
            mvc.perform(delete(url)).andExpect(status().isNoContent());
            assertThat(shot.getParent()).as("screenshots after deleting the " + scope).doesNotExist();
        }
    }

    @Test
    void pendingRunAlsoBlocksDeletion() throws Exception {
        Tree t = tree();
        TestRun run = saveRun(t.caseId(), RunStatus.PENDING);
        mvc.perform(delete("/api/cases/" + t.caseId())).andExpect(status().isBadRequest());
        runRepository.delete(run); // không để run PENDING ảnh hưởng test khác dùng chung DB
    }
}
