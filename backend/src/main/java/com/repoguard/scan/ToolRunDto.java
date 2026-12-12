package com.repoguard.scan;

import com.repoguard.contract.Tool;

public record ToolRunDto(
        Tool tool,
        String status,
        long durationMs,
        String error
) {
    public static ToolRunDto from(ToolRunEntity entity) {
        return new ToolRunDto(
                entity.getTool(),
                entity.getStatus(),
                entity.getDurationMs(),
                entity.getError()
        );
    }
}
