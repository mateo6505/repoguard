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
public class SemgrepScanner implements RepoScanner {

    private static final String DOCKER_IMAGE = "semgrep/semgrep:1.95.0";
    private final SarifParser sarifParser;
    private final String mode;
    private final long timeoutSeconds;

    public SemgrepScanner(
            SarifParser sarifParser,
            @Value("${repoguard.tools.mode:docker}") String mode,
            @Value("${repoguard.tools.timeout-seconds:120}") long timeoutSeconds) {
        this.sarifParser = sarifParser;
        this.mode = mode;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public Tool tool() {
        return Tool.SEMGREP;
    }

    @Override
    public List<Finding> scan(Path repoRoot) throws IOException, InterruptedException {
        Path sarifOut = Files.createTempFile("semgrep-", ".sarif");
        try {
            List<String> cmd = "local".equalsIgnoreCase(mode)
                    ? List.of("semgrep", "scan", "--config", "auto", "--metrics=off",
                            "--sarif", "--output", sarifOut.toString(), repoRoot.toString())
                    : List.of("docker", "run", "--rm",
                            "-v", repoRoot.toAbsolutePath() + ":/src:ro",
                            "-v", sarifOut.toAbsolutePath() + ":/out/results.sarif",
                            DOCKER_IMAGE,
                            "semgrep", "scan", "--config", "auto", "--metrics=off",
                            "--sarif", "--output", "/out/results.sarif", "/src");

            ToolRunner.run(cmd, timeoutSeconds);
            return Files.size(sarifOut) > 0
                    ? sarifParser.parse(sarifOut, Tool.SEMGREP, Category.CODE)
                    : List.of();
        } finally {
            Files.deleteIfExists(sarifOut);
        }
    }
}
