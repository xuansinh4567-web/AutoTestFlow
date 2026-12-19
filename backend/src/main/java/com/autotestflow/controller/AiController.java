package com.autotestflow.controller;

import com.autotestflow.ai.AiStepGenerator;
import com.autotestflow.ai.GeminiClient;
import com.autotestflow.dto.request.GenerateStepsRequest;
import com.autotestflow.dto.response.AiStatusResponse;
import com.autotestflow.dto.response.GenerateStepsResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiStepGenerator generator;
    private final GeminiClient gemini;

    /** FE dùng để ẩn/hiện tính năng AI. */
    @GetMapping("/status")
    public AiStatusResponse status() {
        return new AiStatusResponse(gemini.enabled(), gemini.model());
    }

    /** Sinh bản nháp steps — KHÔNG lưu DB; người dùng duyệt rồi lưu qua API test case. */
    @PostMapping("/generate-steps")
    public GenerateStepsResponse generate(@Valid @RequestBody GenerateStepsRequest req) {
        return generator.generate(req);
    }
}
