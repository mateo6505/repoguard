package com.repoguard.engine.sarif;

import com.repoguard.contract.Category;
import com.repoguard.contract.Finding;
import com.repoguard.contract.Severity;
import com.repoguard.contract.Tool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SarifParserTest {

    @Test
    void parsesBasicSarif(@TempDir Path tempDir) throws Exception {
        Path sarif = tempDir.resolve("sample.sarif");
        Files.writeString(sarif, """
                {
                  "version": "2.1.0",
                  "runs": [{
                    "results": [{
                      "ruleId": "java.lang.security.sql-injection",
                      "level": "error",
                      "message": { "text": "Possible SQL injection" },
                      "locations": [{
                        "physicalLocation": {
                          "artifactLocation": { "uri": "src/App.java" },
                          "region": {
                            "startLine": 42,
                            "snippet": { "text": "stmt.execute(q);" }
                          }
                        }
                      }]
                    }]
                  }]
                }
                """);

        SarifParser parser = new SarifParser();
        List<Finding> findings = parser.parse(sarif, Tool.SEMGREP, Category.CODE);

        assertEquals(1, findings.size());
        Finding f = findings.get(0);
        assertEquals(Tool.SEMGREP, f.tool());
        assertEquals(Category.CODE, f.category());
        assertEquals(Severity.HIGH, f.severity());
        assertEquals("src/App.java", f.file());
        assertEquals(42, f.line());
    }
}
