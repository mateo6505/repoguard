package com.repoguard.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.Role;
import com.repoguard.contract.Severity;
import com.repoguard.contract.Tool;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ScanServiceTest {

    @Test
    void enforcesOwnershipAndFiltersFindings() {
        ScanRepository scanRepo = mock(ScanRepository.class);
        FindingRepository findingRepo = mock(FindingRepository.class);
        ToolRunRepository toolRunRepo = mock(ToolRunRepository.class);
        ScanRunner scanRunner = mock(ScanRunner.class);
        ScanService service = new ScanService(scanRepo, findingRepo, toolRunRepo, scanRunner);

        UUID ownerId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID scanId = UUID.randomUUID();

        ScanEntity scan = new ScanEntity(ownerId, "https://github.com/octocat/Hello-World");
        when(scanRepo.findById(scanId)).thenReturn(Optional.of(scan));
        when(toolRunRepo.findByScanId(scanId)).thenReturn(List.of());

        // Another USER gets 403 Forbidden
        assertThrows(ResponseStatusException.class,
                () -> service.getScan(scanId, otherUserId, Role.USER));

        // ADMIN can access any scan
        assertEquals("https://github.com/octocat/Hello-World",
                service.getScan(scanId, otherUserId, Role.ADMIN).repoUrl());

        // Findings filter by severity/category/tool
        FindingEntity highSecret = mock(FindingEntity.class);
        when(highSecret.getSeverity()).thenReturn(Severity.HIGH);
        when(highSecret.getCategory()).thenReturn(Category.SECRET);
        when(highSecret.getTool()).thenReturn(Tool.GITLEAKS);
        when(highSecret.toContract()).thenReturn(new Finding(
                "1", scanId.toString(), Tool.GITLEAKS, Category.SECRET,
                "aws-key", "AWS key", Severity.HIGH, "app.env", 1, "AKIA...", "Hardcoded key"));

        FindingEntity lowCode = mock(FindingEntity.class);
        when(lowCode.getSeverity()).thenReturn(Severity.LOW);
        when(lowCode.getCategory()).thenReturn(Category.CODE);
        when(lowCode.getTool()).thenReturn(Tool.SEMGREP);

        when(findingRepo.findByScanId(scanId)).thenReturn(List.of(highSecret, lowCode));

        List<Finding> filtered = service.getFindings(
                scanId, ownerId, Role.USER, Severity.HIGH, Category.SECRET, Tool.GITLEAKS);
        assertEquals(1, filtered.size());
        assertEquals("aws-key", filtered.get(0).ruleId());
    }

    @Test
    void createsScanAndStartsAsyncRunner() {
        ScanRepository scanRepo = mock(ScanRepository.class);
        FindingRepository findingRepo = mock(FindingRepository.class);
        ToolRunRepository toolRunRepo = mock(ToolRunRepository.class);
        ScanRunner scanRunner = mock(ScanRunner.class);
        ScanService service = new ScanService(scanRepo, findingRepo, toolRunRepo, scanRunner);

        UUID userId = UUID.randomUUID();
        when(scanRepo.save(any(ScanEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        ScanDto created = service.createScan(userId, "https://github.com/octocat/Hello-World");
        assertEquals("https://github.com/octocat/Hello-World", created.repoUrl());
        verify(scanRunner).runScanAsync(any());
    }
}
