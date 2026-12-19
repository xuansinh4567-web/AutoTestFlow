package com.autotestflow.selenium;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.sun.net.httpserver.HttpServer;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end: API -> @Async executor -> headless Chrome thật.
 * Dùng trang data: URL nên không cần mạng. Cần Google Chrome đã cài trên máy.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TestRunExecutionIT {

    private static final String PAGE = "data:text/html;charset=utf-8," + URLEncoder.encode("""
            <html><head><title>Login Demo</title></head><body>
            <input id="user"><button id="btn" onclick="document.getElementById('msg').innerText='Welcome '+document.getElementById('user').value">Go</button>
            <p id="msg"></p></body></html>""", StandardCharsets.UTF_8).replace("+", "%20");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void passingRun() throws Exception {
        JsonNode run = runCase("""
                {"name":"pass","steps":[
                  {"action":"NAVIGATE","inputValue":"%s"},
                  {"action":"ASSERT_TITLE","expectedValue":"Login Demo"},
                  {"action":"TYPE","locatorType":"ID","locatorValue":"user","inputValue":"Sinh"},
                  {"action":"CLICK","locatorType":"CSS","locatorValue":"#btn"},
                  {"action":"ASSERT_TEXT","locatorType":"ID","locatorValue":"msg","expectedValue":"Welcome Sinh"}
                ]}""".formatted(PAGE));

        assertThat(run.get("status").asText()).isEqualTo("PASSED");
        assertThat(run.get("passedSteps").asInt()).isEqualTo(5);
        assertThat(run.get("logs")).hasSize(5);
    }

    @Test
    void failingRunCapturesScreenshot() throws Exception {
        JsonNode run = runCase("""
                {"name":"fail","steps":[
                  {"action":"NAVIGATE","inputValue":"%s"},
                  {"action":"ASSERT_TEXT","locatorType":"ID","locatorValue":"msg","expectedValue":"Nope","timeoutMs":500}
                ]}""".formatted(PAGE));

        assertThat(run.get("status").asText()).isEqualTo("FAILED");
        JsonNode failedLog = run.get("logs").get(1);
        assertThat(failedLog.get("status").asText()).isEqualTo("FAILED");
        assertThat(failedLog.get("hasScreenshot").asBoolean()).isTrue();

        long runId = run.get("id").asLong();
        mvc.perform(get("/api/runs/" + runId + "/logs/" + failedLog.get("id").asLong() + "/screenshot"))
                .andExpect(status().isOk());

        String html = mvc.perform(get("/api/runs/" + runId + "/report.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("Run #" + runId, "FAILED", "data:image/png;base64,", "Chi tiết từng step");

        byte[] pdf = mvc.perform(get("/api/runs/" + runId + "/report.pdf"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        assertThat(pdf.length).isGreaterThan(10_000); // có font + ảnh nhúng
    }

    /** Lỗi do kịch bản viết sai là FAILED (có log + screenshot), không phải ERROR hạ tầng. */
    @Test
    void scriptMistakesFailTheStepWithScreenshot() throws Exception {
        JsonNode badSelector = runCase("""
                {"name":"bad selector","steps":[
                  {"action":"NAVIGATE","inputValue":"%s"},
                  {"action":"CLICK","locatorType":"CSS","locatorValue":"##bad[","timeoutMs":1000}
                ]}""".formatted(PAGE));
        assertFailedAtStep2(badSelector, "Invalid locator CSS=##bad[");

        JsonNode typeIntoButton = runCase("""
                {"name":"type into button","steps":[
                  {"action":"NAVIGATE","inputValue":"%s"},
                  {"action":"TYPE","locatorType":"ID","locatorValue":"btn","inputValue":"x","timeoutMs":1000}
                ]}""".formatted(PAGE));
        assertFailedAtStep2(typeIntoButton, "Cannot type ID=btn");
    }

    private static void assertFailedAtStep2(JsonNode run, String messagePart) {
        assertThat(run.get("status").asText()).isEqualTo("FAILED");
        assertThat(run.get("errorMessage").asText()).startsWith("Step 2 ").contains(messagePart);
        JsonNode failedLog = run.get("logs").get(1);
        assertThat(failedLog.get("status").asText()).isEqualTo("FAILED");
        assertThat(failedLog.get("hasScreenshot").asBoolean()).isTrue();
    }

    @Test
    void runWholeSuite() throws Exception {
        long projectId = idOf(post("/api/projects"), "{\"name\":\"Suite-" + System.nanoTime() + "\"}");
        long suiteId = idOf(post("/api/projects/" + projectId + "/suites"), "{\"name\":\"S\"}");
        String step = "{\"action\":\"NAVIGATE\",\"inputValue\":\"%s\"}".formatted(PAGE);
        idOf(post("/api/suites/" + suiteId + "/cases"), "{\"name\":\"a\",\"steps\":[" + step + "]}");
        idOf(post("/api/suites/" + suiteId + "/cases"), "{\"name\":\"b\",\"steps\":[" + step + "]}");
        idOf(post("/api/suites/" + suiteId + "/cases"), "{\"name\":\"empty\",\"steps\":[]}");

        JsonNode runs = mapper.readTree(mvc.perform(post("/api/suites/" + suiteId + "/runs"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString());
        assertThat(runs).hasSize(2); // case không có step bị bỏ qua
        for (JsonNode r : runs) {
            assertThat(waitFinished(r.get("id").asLong()).get("status").asText()).isEqualTo("PASSED");
        }
    }

    /** Step "/login" mở dưới Base URL của project — server HTTP thật trên máy, không cần mạng ngoài. */
    @Test
    void relativeUrlOpensUnderProjectBaseUrl() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/app/login", exchange -> {
            byte[] body = "<html><head><title>Shop Login</title></head><body>ok</body></html>"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/app/";
            long projectId = idOf(post("/api/projects"),
                    "{\"name\":\"Base-" + System.nanoTime() + "\",\"baseUrl\":\"" + base + "\"}");
            long suiteId = idOf(post("/api/projects/" + projectId + "/suites"), "{\"name\":\"S\"}");
            long caseId = idOf(post("/api/suites/" + suiteId + "/cases"), """
                    {"name":"relative","steps":[
                      {"action":"NAVIGATE","inputValue":"/login"},
                      {"action":"ASSERT_TITLE","expectedValue":"Shop Login"}
                    ]}""");

            JsonNode run = runExisting(caseId);
            assertThat(run.get("status").asText()).isEqualTo("PASSED");
            assertThat(run.get("logs").get(0).get("message").asText()).isEqualTo("Opened " + base + "login");
        } finally {
            server.stop(0);
        }
    }

    private JsonNode runCase(String caseJson) throws Exception {
        long projectId = idOf(post("/api/projects"), "{\"name\":\"IT-" + System.nanoTime() + "\"}");
        long suiteId = idOf(post("/api/projects/" + projectId + "/suites"), "{\"name\":\"S\"}");
        return runExisting(idOf(post("/api/suites/" + suiteId + "/cases"), caseJson));
    }

    private JsonNode runExisting(long caseId) throws Exception {
        String created = mvc.perform(post("/api/cases/" + caseId + "/runs"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return waitFinished(mapper.readTree(created).get("id").asLong());
    }

    private JsonNode waitFinished(long runId) throws Exception {
        long deadline = System.currentTimeMillis() + 90_000;
        while (System.currentTimeMillis() < deadline) {
            JsonNode run = mapper.readTree(mvc.perform(get("/api/runs/" + runId))
                    .andReturn().getResponse().getContentAsString());
            String st = run.get("status").asText();
            if (!st.equals("PENDING") && !st.equals("RUNNING")) return run;
            Thread.sleep(500);
        }
        throw new AssertionError("Run " + runId + " did not finish in time");
    }

    private long idOf(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req, String body)
            throws Exception {
        String json = mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }
}
