package com.autotestflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Mô tả luồng test bằng tiếng Việt/Anh; startUrl (tùy chọn) để AI đọc trang và dùng locator thật. */
public record GenerateStepsRequest(
        @NotBlank @Size(max = 2000) String description,
        @Size(max = 500) String startUrl,
        Boolean inspectPage
) {
    public boolean shouldInspect() {
        return inspectPage == null || inspectPage;
    }
}
