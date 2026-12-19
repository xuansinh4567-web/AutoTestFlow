package com.autotestflow.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CrudApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private long createAndGetId(String url, String body) throws Exception {
        String json = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(json);
        return node.get("id").asLong();
    }

    @Test
    void fullCrudFlow() throws Exception {
        long projectId = createAndGetId("/api/projects", """
                {"name":"Demo","baseUrl":"https://example.com"}""");
        long suiteId = createAndGetId("/api/projects/" + projectId + "/suites", """
                {"name":"Smoke"}""");
        long caseId = createAndGetId("/api/suites/" + suiteId + "/cases", """
                {"name":"Open home","steps":[
                  {"action":"NAVIGATE","inputValue":"https://example.com"},
                  {"action":"ASSERT_TITLE","expectedValue":"Example"}
                ]}""");

        mvc.perform(get("/api/cases/" + caseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(2))
                .andExpect(jsonPath("$.steps[1].stepOrder").value(2));

        mvc.perform(put("/api/cases/" + caseId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Open home v2","steps":[{"action":"NAVIGATE","inputValue":"https://example.org"}]}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Open home v2"))
                .andExpect(jsonPath("$.steps.length()").value(1));

        mvc.perform(get("/api/projects/" + projectId))
                .andExpect(jsonPath("$.suiteCount").value(1));

        mvc.perform(delete("/api/projects/" + projectId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/cases/" + caseId)).andExpect(status().isNotFound());
    }

    @Test
    void invalidStepIsRejected() throws Exception {
        long projectId = createAndGetId("/api/projects", """
                {"name":"Validation"}""");
        long suiteId = createAndGetId("/api/projects/" + projectId + "/suites", """
                {"name":"S"}""");
        mvc.perform(post("/api/suites/" + suiteId + "/cases").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Bad","steps":[{"action":"CLICK"}]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Step 1 (CLICK): locatorType and locatorValue are required"));
    }

    @Test
    void projectAndSuiteCanBeEdited() throws Exception {
        long projectId = createAndGetId("/api/projects", """
                {"name":"Shop typo"}""");
        createAndGetId("/api/projects", """
                {"name":"Shop other"}""");
        long suiteId = createAndGetId("/api/projects/" + projectId + "/suites", """
                {"name":"Dang nhap"}""");

        mvc.perform(put("/api/projects/" + projectId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Shop","baseUrl":"https://shop.example","description":"Web bán hàng"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Shop"))
                .andExpect(jsonPath("$.baseUrl").value("https://shop.example"))
                .andExpect(jsonPath("$.suiteCount").value(1));

        mvc.perform(put("/api/projects/" + projectId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"shop OTHER"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Project name 'shop OTHER' already exists"));

        mvc.perform(put("/api/suites/" + suiteId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Đăng nhập","description":"Các luồng login"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Đăng nhập"))
                .andExpect(jsonPath("$.projectId").value(projectId));
    }

    @Test
    void relativeNavigateUrlNeedsProjectBaseUrl() throws Exception {
        long withBase = createAndGetId("/api/projects", """
                {"name":"Relative with base","baseUrl":"https://the-internet.herokuapp.com/"}""");
        long withoutBase = createAndGetId("/api/projects", """
                {"name":"Relative without base"}""");
        String relativeCase = """
                {"name":"Login","steps":[{"action":"NAVIGATE","inputValue":"/login"}]}""";

        long suiteOk = createAndGetId("/api/projects/" + withBase + "/suites", "{\"name\":\"S\"}");
        long caseId = createAndGetId("/api/suites/" + suiteOk + "/cases", relativeCase);
        mvc.perform(get("/api/cases/" + caseId))
                .andExpect(jsonPath("$.steps[0].inputValue").value("/login")); // lưu nguyên, nối Base URL lúc chạy

        long suiteNoBase = createAndGetId("/api/projects/" + withoutBase + "/suites", "{\"name\":\"S\"}");
        mvc.perform(post("/api/suites/" + suiteNoBase + "/cases").contentType(MediaType.APPLICATION_JSON).content(relativeCase))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Step 1 (NAVIGATE): relative URL needs the project's Base URL (http:// or https://)"));
    }

    @Test
    void baseUrlMustBeAWebUrl() throws Exception {
        mvc.perform(post("/api/projects").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Bad base","baseUrl":"shop.vn"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.baseUrl").value("must start with http:// or https://"));
        createAndGetId("/api/projects", """
                {"name":"Empty base","baseUrl":""}""");
    }

    @Test
    void blankNameFailsValidation() throws Exception {
        mvc.perform(post("/api/projects").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }
}
