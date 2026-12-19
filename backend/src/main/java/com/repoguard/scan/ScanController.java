package com.repoguard.scan;

import com.repoguard.common.RateLimiter;
import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.Role;
import com.repoguard.contract.Severity;
import com.repoguard.contract.Tool;
import com.repoguard.recommendation.AiAdvisorService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/scans")
public class ScanController {

    private final ScanService scanService;
    private final RateLimiter rateLimiter;
    private final AiAdvisorService aiAdvisorService;

    public ScanController(ScanService scanService, RateLimiter rateLimiter, AiAdvisorService aiAdvisorService) {
        this.scanService = scanService;
        this.rateLimiter = rateLimiter;
        this.aiAdvisorService = aiAdvisorService;
    }

    @PostMapping
    public ResponseEntity<ScanDto> createScan(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateScanRequestDto request) {
        UUID userId = UUID.fromString(jwt.getSubject());
        rateLimiter.checkAllowed(userId.toString());
        return ResponseEntity.status(HttpStatus.CREATED).body(scanService.createScan(userId, request.repoUrl()));
    }

    @GetMapping
    public List<ScanDto> listScans(@AuthenticationPrincipal Jwt jwt) {
        return scanService.listScans(UUID.fromString(jwt.getSubject()), extractRole(jwt));
    }

    @GetMapping("/{id}")
    public ScanDto getScan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return scanService.getScan(id, UUID.fromString(jwt.getSubject()), extractRole(jwt));
    }

    @GetMapping("/{id}/findings")
    public List<Finding> getFindings(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) Tool tool) {
        return scanService.getFindings(
                id,
                UUID.fromString(jwt.getSubject()),
                extractRole(jwt),
                severity,
                category,
                tool
        );
    }

    @GetMapping("/{id}/recommendation")
    public ResponseEntity<String> getRecommendation(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        String json = scanService.getRecommendationJson(id, UUID.fromString(jwt.getSubject()), extractRole(jwt));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(json);
    }

    @PostMapping("/{id}/ai-advice")
    public Map<String, String> getAiAdvice(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        UUID userId = UUID.fromString(jwt.getSubject());
        Role role = extractRole(jwt);
        ScanDto scan = scanService.getScan(id, userId, role);
        List<Finding> findings = scanService.getFindings(id, userId, role, null, null, null);
        return aiAdvisorService.advise(scan, findings);
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<Map<String, Object>> exportScan(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "json") String format) {
        UUID userId = UUID.fromString(jwt.getSubject());
        Role role = extractRole(jwt);
        ScanDto scan = scanService.getScan(id, userId, role);
        List<Finding> findings = scanService.getFindings(id, userId, role, null, null, null);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"repoguard-" + id + "." + format + "\"")
                .body(Map.of("scan", scan, "findings", findings));
    }

    private Role extractRole(Jwt jwt) {
        String roleClaim = jwt.getClaimAsString("role");
        return roleClaim == null ? Role.USER : Role.valueOf(roleClaim);
    }
}
