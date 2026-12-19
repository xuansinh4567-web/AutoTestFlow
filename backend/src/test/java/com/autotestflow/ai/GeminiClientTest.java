package com.autotestflow.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Không gọi Gemini thật: MockRestServiceServer giả lập HTTP response. */
class GeminiClientTest {

    private static final String BASE = "https://gemini.test/v1beta";
    private final ObjectMapper mapper = new ObjectMapper();
    private MockRestServiceServer server;
    private GeminiClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new GeminiClient(new AiProperties("test-key", "gemini-test", BASE, 1000, 80), mapper, builder.build());
    }

    @Test
    void sendsStructuredOutputRequestAndParsesText() {
        server.expect(requestTo(BASE + "/models/gemini-test:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.type").value("object"))
                .andExpect(jsonPath("$.systemInstruction.parts[0].text").value("sys"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("user"))
                .andRespond(withSuccess("""
                        {"candidates":[{"finishReason":"STOP","content":{"parts":[
                          {"text":"thinking...","thought":true},
                          {"text":"{\\"name\\":\\"Login\\","},
                          {"text":"\\"steps\\":[]}"}
                        ]}}],"usageMetadata":{"promptTokenCount":10,"candidatesTokenCount":5}}
                        """, MediaType.APPLICATION_JSON));

        JsonNode result = client.generateJson("sys", "user", mapper.createObjectNode().put("type", "object"));

        assertThat(result.get("name").asText()).isEqualTo("Login");
        assertThat(result.get("steps").isArray()).isTrue();
        server.verify();
    }

    @Test
    void blockedPromptIsReported() {
        server.expect(requestTo(BASE + "/models/gemini-test:generateContent"))
                .andRespond(withSuccess("{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.generateJson("s", "u", mapper.createObjectNode()))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("SAFETY");
    }

    @Test
    void rateLimitIsTranslated() {
        server.expect(requestTo(BASE + "/models/gemini-test:generateContent"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> client.generateJson("s", "u", mapper.createObjectNode()))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("429")
                .extracting(e -> ((AiException) e).getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void missingKeyMeansNotConfigured() {
        GeminiClient noKey = new GeminiClient(new AiProperties("", "m", BASE, 1000, 80), mapper,
                RestClient.builder().requestFactory(new SimpleClientHttpRequestFactory()).build());
        assertThatThrownBy(() -> noKey.generateJson("s", "u", mapper.createObjectNode()))
                .isInstanceOf(AiException.class)
                .extracting(e -> ((AiException) e).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }
}
