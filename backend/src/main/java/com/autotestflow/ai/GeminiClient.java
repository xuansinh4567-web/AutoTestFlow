package com.autotestflow.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Gọi Gemini API (REST generateContent) và ép kết quả theo JSON Schema (structured output),
 * nên không phải "cắt" JSON từ văn bản tự do.
 */
@Slf4j
@Component
public class GeminiClient {

    private final AiProperties props;
    private final ObjectMapper mapper;
    private final RestClient restClient;

    @org.springframework.beans.factory.annotation.Autowired
    public GeminiClient(AiProperties props, ObjectMapper mapper, RestClient.Builder builder) {
        this(props, mapper, builder.requestFactory(timeouts(props.timeoutMs())).baseUrl(props.baseUrl()).build());
    }

    /** Cho test: truyền RestClient đã gắn MockRestServiceServer. */
    GeminiClient(AiProperties props, ObjectMapper mapper, RestClient restClient) {
        this.props = props;
        this.mapper = mapper;
        this.restClient = restClient;
    }

    private static SimpleClientHttpRequestFactory timeouts(int ms) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(ms);
        factory.setReadTimeout(ms);
        return factory;
    }

    public boolean enabled() {
        return props.enabled();
    }

    public String model() {
        return props.model();
    }

    /**
     * @return JSON (đã parse) khớp với {@code schema}
     */
    public JsonNode generateJson(String systemInstruction, String userPrompt, JsonNode schema) {
        if (!props.enabled()) throw AiException.notConfigured();

        ObjectNode body = mapper.createObjectNode();
        body.putObject("systemInstruction").putArray("parts").addObject().put("text", systemInstruction);
        body.putArray("contents").addObject()
                .put("role", "user")
                .putArray("parts").addObject().put("text", userPrompt);
        ObjectNode config = body.putObject("generationConfig");
        config.put("responseMimeType", "application/json");
        config.set("responseJsonSchema", schema);
        config.put("temperature", 0.2); // ít "sáng tạo" → steps ổn định hơn

        JsonNode response;
        try {
            response = restClient.post()
                    .uri("/models/{model}:generateContent", props.model())
                    .header("x-goog-api-key", props.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            log.warn("Gemini HTTP {}: {}", e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new AiException(HttpStatus.BAD_GATEWAY, describeHttpError(e), e);
        } catch (RestClientException e) {
            throw new AiException(HttpStatus.BAD_GATEWAY, "Không gọi được Gemini API: " + e.getMessage(), e);
        }
        return parse(response);
    }

    JsonNode parse(JsonNode response) {
        if (response == null) throw new AiException(HttpStatus.BAD_GATEWAY, "Gemini trả về rỗng");

        String blockReason = response.path("promptFeedback").path("blockReason").asText("");
        if (!blockReason.isEmpty()) {
            throw new AiException(HttpStatus.BAD_GATEWAY, "Gemini từ chối yêu cầu (" + blockReason + ")");
        }
        JsonNode candidate = response.path("candidates").path(0);
        String finish = candidate.path("finishReason").asText("");
        if (!finish.isEmpty() && !finish.equals("STOP")) {
            throw new AiException(HttpStatus.BAD_GATEWAY, "Gemini dừng bất thường (finishReason=" + finish + ")");
        }

        // Model "thinking" có thể trả thêm part suy luận → bỏ qua part có thought=true, nối các part text còn lại
        StringBuilder text = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            if (!part.path("thought").asBoolean(false) && part.has("text")) text.append(part.get("text").asText());
        }
        if (text.isEmpty()) throw new AiException(HttpStatus.BAD_GATEWAY, "Gemini không trả về nội dung");

        JsonNode usage = response.path("usageMetadata");
        log.info("Gemini {} tokens: prompt={} output={}", props.model(),
                usage.path("promptTokenCount").asInt(), usage.path("candidatesTokenCount").asInt());
        try {
            return mapper.readTree(text.toString());
        } catch (Exception e) {
            throw new AiException(HttpStatus.BAD_GATEWAY, "Kết quả của Gemini không phải JSON hợp lệ", e);
        }
    }

    private static String describeHttpError(RestClientResponseException e) {
        return switch (e.getStatusCode().value()) {
            case 400 -> "Gemini từ chối request (400) — kiểm tra GEMINI_MODEL có tồn tại không";
            case 401, 403 -> "GEMINI_API_KEY không hợp lệ hoặc không có quyền (" + e.getStatusCode().value() + ")";
            case 404 -> "Không tìm thấy model — kiểm tra GEMINI_MODEL";
            case 429 -> "Vượt giới hạn gọi Gemini (429) — thử lại sau ít phút";
            default -> "Gemini API lỗi " + e.getStatusCode().value();
        };
    }
}
