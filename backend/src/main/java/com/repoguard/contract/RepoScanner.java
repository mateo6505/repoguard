package com.repoguard.contract;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** FROZEN: change only via the integrator. */
public interface RepoScanner {
    Tool tool();

    List<Finding> scan(Path repoRoot) throws IOException, InterruptedException;
}
