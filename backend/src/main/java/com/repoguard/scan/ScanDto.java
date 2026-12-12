package com.repoguard.scan;

import com.repoguard.contract.ScanStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ScanDto(
        UUID id,
        String repoUrl,
        ScanStatus status,
        Instant createdAt,
        Instant finishedAt,
        int findingsCount,
        String error,
        List<ToolRunDto> toolRuns
) {
    public static ScanDto from(ScanEntity scan, List<ToolRunEntity> toolRuns) {
        List<ToolRunDto> runDtos = toolRuns.stream().map(ToolRunDto::from).toList();
        return new ScanDto(
                scan.getId(),
                scan.getRepoUrl(),
                scan.getStatus(),
                scan.getCreatedAt(),
                scan.getFinishedAt(),
                scan.getFindingsCount(),
                scan.getError(),
                runDtos
        );
    }
}
