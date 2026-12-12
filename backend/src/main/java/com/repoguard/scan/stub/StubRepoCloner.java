package com.repoguard.scan.stub;

import com.repoguard.contract.RepoCloner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class StubRepoCloner implements RepoCloner {

    @Override
    public Path clone(String repoUrl) throws IOException {
        Path tempDir = Files.createTempDirectory("repoguard-stub-");
        Files.writeString(tempDir.resolve("pom.xml"), "<project></project>\n");
        Files.createDirectories(tempDir.resolve("src"));
        Files.writeString(tempDir.resolve("src/Main.java"), "public class Main {}\n");
        return tempDir;
    }

    @Override
    public void cleanup(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }
}
