package com.repoguard.recommendation;

import com.repoguard.contract.Category;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RecommendationClient {

    private static final Logger log = LoggerFactory.getLogger(RecommendationClient.class);

    private final RestClient restClient;

    public RecommendationClient(@Value("${repoguard.ml.base-url:http://localhost:8000}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public String recommend(List<String> files, Map<Category, Long> findingsSummary) {
        Map<String, Long> summaryPayload = new LinkedHashMap<>();
        for (Category category : Category.values()) {
            summaryPayload.put(category.name(), findingsSummary.getOrDefault(category, 0L));
        }

        Map<String, Object> requestBody = Map.of(
                "files", files,
                "findingsSummary", summaryPayload
        );

        try {
            return restClient.post()
                    .uri("/recommend")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
        } catch (Exception e) {
            log.warn("ML service recommendation call failed: {}", e.getMessage());
            return null;
        }
    }
}
