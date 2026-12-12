package com.repoguard.scan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateScanRequestDto(
        @NotBlank(message = "repoUrl is required")
        @Pattern(
                regexp = "^https://github\\.com/[\\w.-]+/[\\w.-]+/?$",
                message = "Only public GitHub URLs (https://github.com/owner/repo) are allowed"
        )
        String repoUrl
) {
    public CreateScanRequestDto {
        repoUrl = repoUrl == null ? null : repoUrl.trim();
    }
}
