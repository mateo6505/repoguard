package com.repoguard.scan;

import com.repoguard.contract.Tool;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "tool_runs")
public class ToolRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "scan_id", nullable = false)
    private UUID scanId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Tool tool;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(columnDefinition = "TEXT")
    private String error;

    public ToolRunEntity() {
    }

    public ToolRunEntity(UUID scanId, Tool tool, String status, long durationMs, String error) {
        this.scanId = scanId;
        this.tool = tool;
        this.status = status;
        this.durationMs = durationMs;
        this.error = error;
    }

    public UUID getId() {
        return id;
    }

    public UUID getScanId() {
        return scanId;
    }

    public Tool getTool() {
        return tool;
    }

    public String getStatus() {
        return status;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getError() {
        return error;
    }
}
