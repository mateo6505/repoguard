package com.repoguard.contract;

/** FROZEN: change only via the integrator. */
public record Finding(
        String id,
        String scanId,
        Tool tool,
        Category category,
        String ruleId,
        String title,
        Severity severity,
        String file,
        Integer line,
        String snippet,
        String description
) {
}
