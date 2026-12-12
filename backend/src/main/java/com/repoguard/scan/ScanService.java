package com.repoguard.scan;

import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.Role;
import com.repoguard.contract.Severity;
import com.repoguard.contract.Tool;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ScanService {

    private final ScanRepository scanRepository;
    private final FindingRepository findingRepository;
    private final ToolRunRepository toolRunRepository;
    private final ScanRunner scanRunner;

    public ScanService(
            ScanRepository scanRepository,
            FindingRepository findingRepository,
            ToolRunRepository toolRunRepository,
            ScanRunner scanRunner) {
        this.scanRepository = scanRepository;
        this.findingRepository = findingRepository;
        this.toolRunRepository = toolRunRepository;
        this.scanRunner = scanRunner;
    }

    public ScanDto createScan(UUID userId, String repoUrl) {
        ScanEntity saved = scanRepository.save(new ScanEntity(userId, repoUrl));
        scanRunner.runScanAsync(saved.getId());
        return ScanDto.from(saved, List.of());
    }

    public List<ScanDto> listScans(UUID userId, Role role) {
        List<ScanEntity> scans = (role == Role.ADMIN)
                ? scanRepository.findAllByOrderByCreatedAtDesc()
                : scanRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return scans.stream()
                .map(scan -> ScanDto.from(scan, toolRunRepository.findByScanId(scan.getId())))
                .toList();
    }

    public ScanDto getScan(UUID scanId, UUID userId, Role role) {
        ScanEntity scan = loadAuthorizedScan(scanId, userId, role);
        return ScanDto.from(scan, toolRunRepository.findByScanId(scanId));
    }

    public List<Finding> getFindings(
            UUID scanId,
            UUID userId,
            Role role,
            Severity severity,
            Category category,
            Tool tool) {
        loadAuthorizedScan(scanId, userId, role);

        return findingRepository.findByScanId(scanId).stream()
                .filter(f -> severity == null || f.getSeverity() == severity)
                .filter(f -> category == null || f.getCategory() == category)
                .filter(f -> tool == null || f.getTool() == tool)
                .map(FindingEntity::toContract)
                .toList();
    }

    public String getRecommendationJson(UUID scanId, UUID userId, Role role) {
        ScanEntity scan = loadAuthorizedScan(scanId, userId, role);
        String json = scan.getRecommendationJson();
        if (json == null || json.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recommendation not available yet");
        }
        return json;
    }

    private ScanEntity loadAuthorizedScan(UUID scanId, UUID userId, Role role) {
        ScanEntity scan = scanRepository.findById(scanId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scan not found: " + scanId));

        if (role != Role.ADMIN && !scan.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this scan");
        }
        return scan;
    }
}
