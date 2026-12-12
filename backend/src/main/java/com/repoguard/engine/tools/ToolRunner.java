package com.repoguard.engine.tools;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

final class ToolRunner {

    private ToolRunner() {
    }

    static int run(List<String> command, long timeoutSeconds) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IOException("Scanner timed out after " + timeoutSeconds + "s: " + command.get(0));
        }
        return process.exitValue();
    }
}
