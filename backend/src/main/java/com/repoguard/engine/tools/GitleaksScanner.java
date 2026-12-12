package com.repoguard.engine.tools;

import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.RepoScanner;
import com.repoguard.contract.Tool;
import com.repoguard.engine.sarif.SarifParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Component
public class GitleaksScanner implements RepoScanner {

    private static final String DOCKER_IMAGE = "zricethezav/gitleaks:v8.21.2";
    private final SarifParser sarifParser;
    private final String mode;
    private final long timeoutSeconds;

    public GitleaksScanner(
            SarifParser sarifParser,
            @Value("${repoguard.tools.mode:docker}") String mode,
            @Value("${repoguard.tools.timeout-seconds:120}") long timeoutSeconds) {
        this.sarifParser = sarifParser;
        this.mode = mode;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public Tool tool() {
        return Tool.GITLEAKS;
    }

    @Override
    public List<Finding> scan(Path repoRoot) throws IOException, InterruptedException {
        Path sarifOut = Files.createTempFile("gitleaks-", ".sarif");
        try {
            List<String> cmd = "local".equalsIgnoreCase(mode)
                    ? List.of("gitleaks", "detect", "--source", repoRoot.toString(),
                            "--report-format", "sarif", "--report-path", sarifOut.toString(), "--no-git")
                    : List.of("docker", "run", "--rm",
                            "-v", repoRoot.toAbsolutePath() + ":/src:ro",
                            "-v", sarifOut.toAbsolutePath() + ":/out/results.sarif",
                            DOCKER_IMAGE,
                            "detect", "--source", "/src",
                            "--report-format", "sarif", "--report-path", "/out/results.sarif", "--no-git");

            ToolRunner.run(cmd, timeoutSeconds);
            return Files.size(sarifOut) > 0
                    ? sarifParser.parse(sarifOut, Tool.GITLEAKS, Category.SECRET)
                    : List.of();
        } finally {
            Files.deleteIfExists(sarifOut);
        }
    }
}
