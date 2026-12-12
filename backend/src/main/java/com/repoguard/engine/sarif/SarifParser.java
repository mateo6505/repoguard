package com.repoguard.engine.sarif;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.Severity;
import com.repoguard.contract.Tool;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class SarifParser {

    private static final int MAX_SNIPPET_LENGTH = 500;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Finding> parse(Path sarifFile, Tool tool, Category defaultCategory) throws IOException {
        JsonNode root = objectMapper.readTree(sarifFile.toFile());
        List<Finding> findings = new ArrayList<>();

        JsonNode runs = root.path("runs");
        if (!runs.isArray()) {
            return findings;
        }

        for (JsonNode run : runs) {
            JsonNode results = run.path("results");
            if (!results.isArray()) {
                continue;
            }
            for (JsonNode result : results) {
                findings.add(toFinding(result, tool, defaultCategory));
            }
        }
        return findings;
    }

    private Finding toFinding(JsonNode result, Tool tool, Category defaultCategory) {
        String ruleId = result.path("ruleId").asText("unknown");
        String message = result.path("message").path("text").asText("");
        Severity severity = mapSeverity(result.path("level").asText("warning"));

        JsonNode location = result.path("locations").path(0).path("physicalLocation");
        String file = location.path("artifactLocation").path("uri").asText("");
        JsonNode region = location.path("region");
        Integer line = region.has("startLine") ? region.get("startLine").asInt() : null;
        String snippet = truncate(region.path("snippet").path("text").asText(""));

        Category category = defaultCategory;
        if (tool == Tool.TRIVY && (ruleId.startsWith("DS") || ruleId.startsWith("AVD-"))) {
            category = Category.CONFIG;
        }

        return new Finding(
                UUID.randomUUID().toString(),
                null,
                tool,
                category,
                ruleId,
                message.isEmpty() ? ruleId : truncate(message),
                severity,
                file,
                line,
                snippet,
                message
        );
    }

    private Severity mapSeverity(String level) {
        return switch (level.toLowerCase()) {
            case "error" -> Severity.HIGH;
            case "warning" -> Severity.MEDIUM;
            case "note", "none" -> Severity.LOW;
            default -> Severity.MEDIUM;
        };
    }

    private String truncate(String text) {
        if (text == null || text.length() <= MAX_SNIPPET_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_SNIPPET_LENGTH);
    }
}
