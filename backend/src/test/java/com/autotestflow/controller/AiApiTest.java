package com.autotestflow.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Profile test không có GEMINI_API_KEY → tính năng AI phải tắt gọn gàng (503), không crash. */
@SpringBootTest(properties = "app.ai.gemini.api-key=")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiApiTest {

    @Autowired MockMvc mvc;

    @Test
    void statusReportsDisabledWithoutKey() throws Exception {
        mvc.perform(get("/api/ai/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.model").isNotEmpty());
    }

    @Test
    void generateReturns503WithoutKey() throws Exception {
        mvc.perform(post("/api/ai/generate-steps").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Đăng nhập thành công\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("GEMINI_API_KEY")));
    }

    @Test
    void descriptionIsRequired() throws Exception {
        mvc.perform(post("/api/ai/generate-steps").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.description").exists());
    }
}
