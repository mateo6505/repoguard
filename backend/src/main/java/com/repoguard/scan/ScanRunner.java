package com.repoguard.scan;

import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.RepoCloner;
import com.repoguard.contract.RepoScanner;
import com.repoguard.contract.ScanStatus;
import com.repoguard.recommendation.RecommendationClient;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class ScanRunner {

    private static final Logger log = LoggerFactory.getLogger(ScanRunner.class);
    private static final int MAX_FILES_FOR_ML = 500;
    private static final Set<String> SKIPPED_DIRS = Set.of(".git", "node_modules", "target", "build", "dist");

    private final ScanRepository scanRepository;
    private final FindingRepository findingRepository;
    private final ToolRunRepository toolRunRepository;
    private final ObjectProvider<RepoCloner> repoClonerProvider;
    private final List<RepoScanner> scanners;
    private final RecommendationClient recommendationClient;
    private final long scanTimeoutSeconds;

    public ScanRunner(
            ScanRepository scanRepository,
            FindingRepository findingRepository,
            ToolRunRepository toolRunRepository,
            ObjectProvider<RepoCloner> repoClonerProvider,
            List<RepoScanner> scanners,
            RecommendationClient recommendationClient,
            @Value("${repoguard.scan.timeout-seconds:120}") long scanTimeoutSeconds) {
        this.scanRepository = scanRepository;
        this.findingRepository = findingRepository;
        this.toolRunRepository = toolRunRepository;
        this.repoClonerProvider = repoClonerProvider;
        this.scanners = scanners;
        this.recommendationClient = recommendationClient;
        this.scanTimeoutSeconds = scanTimeoutSeconds;
    }

    @Async
    public void runScanAsync(UUID scanId) {
        ScanEntity scan = scanRepository.findById(scanId).orElse(null);
        if (scan == null) {
            return;
        }

        RepoCloner repoCloner = repoClonerProvider.getIfAvailable();
        if (repoCloner == null) {
            failScan(scan, "RepoCloner is not configured");
            return;
        }

        Path repoDir = null;
        Instant deadline = Instant.now().plusSeconds(scanTimeoutSeconds);

        try {
            scan.setStatus(ScanStatus.CLONING);
            scanRepository.save(scan);

            repoDir = repoCloner.clone(scan.getRepoUrl());

            scan.setStatus(ScanStatus.SCANNING);
            scanRepository.save(scan);

            List<FindingEntity> savedFindings = new ArrayList<>();
            List<ToolRunEntity> toolRuns = new ArrayList<>();
            Map<Category, Long> summary = new EnumMap<>(Category.class);

            for (RepoScanner scanner : scanners) {
                if (Instant.now().isAfter(deadline)) {
                    throw new IllegalStateException("Scan timed out after " + scanTimeoutSeconds + " seconds");
                }
                long startMs = System.currentTimeMillis();
                try {
                    List<Finding> findings = scanner.scan(repoDir);
                    long durationMs = System.currentTimeMillis() - startMs;
                    toolRuns.add(new ToolRunEntity(scanId, scanner.tool(), "OK", durationMs, null));

                    if (findings != null) {
                        for (Finding finding : findings) {
                            savedFindings.add(new FindingEntity(scanId, finding));
                            summary.merge(finding.category(), 1L, Long::sum);
                        }
                    }
                } catch (Exception e) {
                    long durationMs = System.currentTimeMillis() - startMs;
                    log.warn("Scanner {} failed for scan {}: {}", scanner.tool(), scanId, e.getMessage());
                    toolRuns.add(new ToolRunEntity(scanId, scanner.tool(), "FAILED", durationMs, safeMessage(e)));
                }
            }

            toolRunRepository.saveAll(toolRuns);
            findingRepository.saveAll(savedFindings);

            List<String> files = collectFiles(repoDir);
            String recommendationJson = recommendationClient.recommend(files, summary);
            scan.setRecommendationJson(recommendationJson);

            scan.setFindingsCount(savedFindings.size());
            scan.setStatus(ScanStatus.COMPLETED);
            scan.setFinishedAt(Instant.now());
            scanRepository.save(scan);
        } catch (Exception e) {
            failScan(scan, safeMessage(e));
        } finally {
            if (repoDir != null) {
                try {
                    repoCloner.cleanup(repoDir);
                } catch (Exception cleanupErr) {
                    log.warn("Cleanup failed for {}: {}", repoDir, cleanupErr.getMessage());
                }
            }
        }
    }

    private void failScan(ScanEntity scan, String message) {
        scan.setStatus(ScanStatus.FAILED);
        scan.setError(message);
        scan.setFinishedAt(Instant.now());
        scanRepository.save(scan);
    }

    private List<String> collectFiles(Path repoDir) {
        List<String> files = new ArrayList<>();
        try {
            Files.walkFileTree(repoDir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (!dir.equals(repoDir) && dir.getFileName() != null
                            && SKIPPED_DIRS.contains(dir.getFileName().toString())) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (files.size() >= MAX_FILES_FOR_ML) {
                        return FileVisitResult.TERMINATE;
                    }
                    files.add(repoDir.relativize(file).toString().replace('\\', '/'));
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
        }
        return files;
    }

    private String safeMessage(Exception e) {
        String msg = e.getMessage();
        return (msg == null || msg.isBlank()) ? "Scan failed" : msg;
    }
}
