package com.repoguard.scan.stub;

import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.RepoScanner;
import com.repoguard.contract.Severity;
import com.repoguard.contract.Tool;
import java.nio.file.Path;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class StubRepoScanner implements RepoScanner {

    @Override
    public Tool tool() {
        return Tool.SEMGREP;
    }

    @Override
    public List<Finding> scan(Path repoRoot) {
        return List.of(new Finding(
                null,
                null,
                Tool.SEMGREP,
                Category.CODE,
                "java.lang.security.audit.sample-rule",
                "Sample stub finding",
                Severity.MEDIUM,
                "src/Main.java",
                1,
                "public class Main {}",
                "Stub finding returned when running with the 'stub' profile."
        ));
    }
}
