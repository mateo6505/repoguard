package com.repoguard.recommendation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.repoguard.contract.Finding;
import com.repoguard.scan.ScanDto;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class AiAdvisorService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String model;

    public AiAdvisorService(
            @Value("${repoguard.ai.gemini-api-key:}") String apiKey,
            @Value("${repoguard.ai.gemini-model:gemini-3.5-flash-lite}") String model) {
        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
        this.apiKey = apiKey;
        this.model = model;
    }

    public Map<String, String> advise(ScanDto scan, List<Finding> findings) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured on the server.");
        }

        String prompt = buildPrompt(scan, findings);
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of(
                        "parts", List.of(Map.of("text", prompt))
                ))
        );

        String responseJson;
        try {
            responseJson = restClient.post()
                    .uri("/v1beta/models/{model}:generateContent?key={key}", model, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("Gemini API error: " + e.getMessage(), e);
        }

        try {
            JsonNode root = objectMapper.readTree(responseJson);
            String text = root.path("candidates").path(0)
                    .path("content").path("parts").path(0)
                    .path("text").asText("No advice generated.");
            return Map.of("advice", text);
        } catch (Exception e) {
            return Map.of("advice", "Gemini response parse error: " + e.getMessage());
        }
    }

    private String buildPrompt(ScanDto scan, List<Finding> findings) {
        String topFindings = findings.stream()
                .limit(20)
                .map(f -> String.format("- [%s][%s][%s] %s (%s:%s)",
                        f.severity(), f.tool(), f.category(), f.ruleId(),
                        f.file(), f.line() == null ? "?" : f.line()))
                .collect(Collectors.joining("\n"));

        if (topFindings.isEmpty()) {
            topFindings = "No findings were reported.";
        }

        return """
                You are a practical application security advisor for a student development team.
                Analyze this repository scan and provide concise, actionable advice in plain text:
                1. Overall security posture (1-2 sentences)
                2. Top code & dependency fixes (bullet points)
                3. Recommended GitHub Actions CI/CD security checks

                Repository: %s
                Total findings: %d
                Sample findings (up to 20):
                %s
                """.formatted(scan.repoUrl(), findings.size(), topFindings);
    }
}
