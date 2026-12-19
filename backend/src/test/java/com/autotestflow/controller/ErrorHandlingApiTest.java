package com.autotestflow.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Lỗi do client gửi sai phải là 4xx có message rõ ràng, không phải 500. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ErrorHandlingApiTest {

    @Autowired MockMvc mvc;

    @Test
    void nonNumericIdIs400() throws Exception {
        mvc.perform(get("/api/projects/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'id'"));
    }

    @Test
    void nonNumericQueryParamIs400() throws Exception {
        mvc.perform(get("/api/runs").param("limit", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("'limit'")));
    }

    @Test
    void wrongContentTypeIs415() throws Exception {
        mvc.perform(post("/api/projects").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void wrongMethodIs405WithAllowHeader() throws Exception {
        mvc.perform(patch("/api/projects/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"));
    }

    @Test
    void nullStepIs400() throws Exception {
        mvc.perform(post("/api/suites/1/cases").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"steps\":[null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['steps[0]']").exists());
    }

    @Test
    void moreThan200StepsIs400() throws Exception {
        String step = "{\"action\":\"WAIT\",\"timeoutMs\":1}";
        String steps = String.join(",", java.util.Collections.nCopies(201, step));
        mvc.perform(post("/api/suites/1/cases").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"steps\":[" + steps + "]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.steps", containsString("200")));
    }

    @Test
    void unknownActionNamesTheFieldAndAllowedValues() throws Exception {
        mvc.perform(post("/api/suites/1/cases").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"steps\":[{\"action\":\"FOO\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("'FOO' for 'steps[0].action'")))
                .andExpect(jsonPath("$.message", containsString("NAVIGATE")));
    }
}
