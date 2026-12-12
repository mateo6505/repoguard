package com.repoguard.scan;

import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.Severity;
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
@Table(name = "findings")
public class FindingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "scan_id", nullable = false)
    private UUID scanId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Tool tool;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Category category;

    @Column(name = "rule_id", nullable = false)
    private String ruleId;

    @Column(nullable = false, length = 500)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Column(name = "file_path", nullable = false, length = 1000)
    private String file;

    @Column(name = "line_number")
    private Integer line;

    @Column(length = 500)
    private String snippet;

    @Column(columnDefinition = "TEXT")
    private String description;

    public FindingEntity() {
    }

    public FindingEntity(UUID scanId, Finding finding) {
        this.scanId = scanId;
        this.tool = finding.tool();
        this.category = finding.category();
        this.ruleId = finding.ruleId();
        this.title = finding.title();
        this.severity = finding.severity();
        this.file = finding.file();
        this.line = finding.line();
        this.snippet = trimSnippet(finding.snippet());
        this.description = finding.description();
    }

    public Finding toContract() {
        return new Finding(
                id.toString(),
                scanId.toString(),
                tool,
                category,
                ruleId,
                title,
                severity,
                file,
                line,
                snippet,
                description
        );
    }

    private String trimSnippet(String raw) {
        if (raw == null || raw.length() <= 500) {
            return raw;
        }
        return raw.substring(0, 500);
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

    public Category getCategory() {
        return category;
    }

    public Severity getSeverity() {
        return severity;
    }
}
