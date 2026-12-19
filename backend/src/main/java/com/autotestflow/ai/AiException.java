package com.autotestflow.ai;

import org.springframework.http.HttpStatus;

/** Lỗi khi dùng AI: chưa cấu hình (503) hoặc nhà cung cấp trả lỗi / kết quả không dùng được (502). */
public class AiException extends RuntimeException {

    private final HttpStatus status;

    public AiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public AiException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static AiException notConfigured() {
        return new AiException(HttpStatus.SERVICE_UNAVAILABLE,
                "AI chưa được cấu hình: đặt biến môi trường GEMINI_API_KEY rồi khởi động lại backend");
    }
}
