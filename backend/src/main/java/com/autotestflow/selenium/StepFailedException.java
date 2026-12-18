package com.autotestflow.selenium;

/** Lỗi nghiệp vụ của một step (assert sai, không tìm thấy element...) → run FAILED, không phải ERROR. */
public class StepFailedException extends RuntimeException {
    public StepFailedException(String message) {
        super(message);
    }

    public StepFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
