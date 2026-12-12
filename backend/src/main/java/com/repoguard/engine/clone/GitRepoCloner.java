package com.repoguard.engine.clone;

import com.repoguard.contract.RepoCloner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Component
public class GitRepoCloner implements RepoCloner {

    private final Path baseDir;
    private final long timeoutSeconds;

    public GitRepoCloner(
            @Value("${repoguard.clone.base-dir:#{systemProperties['java.io.tmpdir']}}") String baseDir,
            @Value("${repoguard.clone.timeout-seconds:60}") long timeoutSeconds) {
        this.baseDir = Path.of(baseDir);
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public Path clone(String repoUrl) throws IOException {
        Files.createDirectories(baseDir);
        Path targetDir = Files.createTempDirectory(baseDir, "repoguard-");
        ProcessBuilder pb = new ProcessBuilder(
                "git", "clone",
                "--depth", "1",
                "--no-recurse-submodules",
                "-c", "core.hooksPath=/dev/null",
                repoUrl,
                targetDir.toString()
        );
        pb.redirectErrorStream(true);
        Process process = pb.start();
        try {
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                cleanup(targetDir);
                throw new IOException("Git clone timed out after " + timeoutSeconds + "s");
            }
            if (process.exitValue() != 0) {
                String output = new String(process.getInputStream().readAllBytes());
                cleanup(targetDir);
                throw new IOException("Git clone failed: " + output);
            }
            return targetDir;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            cleanup(targetDir);
            throw new IOException("Git clone interrupted", e);
        }
    }

    @Override
    public void cleanup(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }
}
