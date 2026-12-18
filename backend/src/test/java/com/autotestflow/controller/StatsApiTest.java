package com.autotestflow.controller;

import com.autotestflow.entity.Project;
import com.autotestflow.entity.TestCase;
import com.autotestflow.entity.TestRun;
import com.autotestflow.entity.TestSuite;
import com.autotestflow.entity.enums.RunStatus;
import com.autotestflow.repository.ProjectRepository;
import com.autotestflow.repository.TestCaseRepository;
import com.autotestflow.repository.TestRunRepository;
import com.autotestflow.repository.TestSuiteRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StatsApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired ProjectRepository projectRepository;
    @Autowired TestSuiteRepository suiteRepository;
    @Autowired TestCaseRepository caseRepository;
    @Autowired TestRunRepository runRepository;

    @Test
    void statsReflectRunResults() throws Exception {
        // DB dùng chung với các test khác → so sánh chênh lệch trước/sau
        JsonNode before = json("/api/stats");
        JsonNode todayBefore = last(json("/api/stats/daily?days=7"));

        Project p = projectRepository.save(Project.builder().name("Stats-" + System.nanoTime()).build());
        TestSuite s = suiteRepository.save(TestSuite.builder().project(p).name("S").build());
        TestCase flaky = caseRepository.save(TestCase.builder().suite(s).name("Flaky checkout").build());
        save(flaky, RunStatus.PASSED, 1000L);
        save(flaky, RunStatus.FAILED, 2000L);
        save(flaky, RunStatus.ERROR, 3000L);

        JsonNode after = json("/api/stats");
        assertThat(after.get("passed").asLong() - before.get("passed").asLong()).isEqualTo(1);
        assertThat(after.get("failed").asLong() - before.get("failed").asLong()).isEqualTo(1);
        assertThat(after.get("error").asLong() - before.get("error").asLong()).isEqualTo(1);
        assertThat(after.get("avgDurationMs").isNull()).isFalse();

        JsonNode daily = json("/api/stats/daily?days=7");
        assertThat(daily).hasSize(7);
        JsonNode today = last(daily);
        assertThat(today.get("date").asText()).isEqualTo(LocalDate.now().toString());
        assertThat(today.get("failed").asLong() - todayBefore.get("failed").asLong()).isEqualTo(1);

        JsonNode top = json("/api/stats/top-failing?limit=50");
        JsonNode mine = null;
        for (JsonNode n : top) if (n.get("testCaseId").asLong() == flaky.getId()) mine = n;
        assertThat(mine).isNotNull();
        assertThat(mine.get("failedRuns").asLong()).isEqualTo(2);
        assertThat(mine.get("totalRuns").asLong()).isEqualTo(3);
        assertThat(mine.get("failRate").asDouble()).isEqualTo(66.7);
    }

    private void save(TestCase tc, RunStatus st, long durationMs) {
        runRepository.save(TestRun.builder().testCase(tc).status(st).durationMs(durationMs).build());
    }

    private JsonNode json(String url) throws Exception {
        return mapper.readTree(mvc.perform(get(url)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private static JsonNode last(JsonNode arr) {
        return arr.get(arr.size() - 1);
    }
}
