package com.autotestflow.dto.response;

import com.autotestflow.dto.request.TestStepRequest;

import java.util.List;

/** Kết quả AI — chỉ là bản nháp: FE hiển thị để người dùng xem/sửa trước khi lưu. */
public record GenerateStepsResponse(String suggestedName, List<TestStepRequest> steps, List<String> warnings,
                                    String model, boolean pageInspected, int pageElementCount) {}
