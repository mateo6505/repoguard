package com.repoguard.contract;

import java.io.IOException;
import java.nio.file.Path;

/** FROZEN: change only via the integrator. */
public interface RepoCloner {
    Path clone(String repoUrl) throws IOException;

    void cleanup(Path dir);
}
