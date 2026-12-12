# API Contract (FROZEN)

> **FROZEN:** Do not modify this file or `backend/src/main/java/com/repoguard/contract/`. If you believe a change is needed, stop and ask the integrator (Mateo).

## Enums
- `Severity`: `LOW | MEDIUM | HIGH | CRITICAL`
- `Category`: `SECRET | DEPENDENCY | CODE | CONFIG`
- `Tool`: `SEMGREP | GITLEAKS | TRIVY`
- `ScanStatus`: `QUEUED | CLONING | SCANNING | COMPLETED | FAILED`
- `Role`: `USER | ADMIN`

## Models
- **Finding:** `{ id, scanId, tool, category, ruleId, title, severity, file, line, snippet, description }`
  - `ruleId`: the tool's own rule ID, unchanged.
  - `snippet`: max 500 characters.
- **Scan:** `{ id, repoUrl, status, createdAt, finishedAt, findingsCount, error, toolRuns: [{ tool, status: "OK"|"FAILED"|"SKIPPED", durationMs, error }] }`

## Auth Endpoints
- `POST /api/auth/register` `{ email, password, displayName }` -> `201` user
- `POST /api/auth/login` `{ email, password }` -> `{ accessToken, expiresInSeconds, user: { id, email, displayName, role } }`
- `GET /api/users/me` -> current user

All `/api/scans/**` endpoints require `Authorization: Bearer <jwt>`.

## Scan Endpoints
- `POST /api/scans` `{ repoUrl }` -> `201` `Scan`
- `GET /api/scans` -> user's scans, newest first
- `GET /api/scans/{id}` -> `Scan`
- `GET /api/scans/{id}/findings?severity=&category=&tool=` -> filtered findings
- `GET /api/scans/{id}/recommendation` -> pipeline recommendation
- Stretch: `GET /api/scans/{id}/export?format=json|sarif`

## Errors
`{ "error": "message" }` with HTTP `400`, `401`, `403`, `404`, or `429`.

## ML Service (`ml-service`)
- `GET /health`
- `POST /recommend`
  - Request: `{ "files": ["pom.xml", "src/Main.java"], "findingsSummary": { "SECRET": 2, "DEPENDENCY": 10, "CODE": 3, "CONFIG": 1 } }`
  - Response: `{ "recommendations": [{ "templateId": "java-maven", "name": "...", "confidence": 0.82, "reason": "...", "yaml": "..." }] }`

## Java Contract (`com.repoguard.contract`)
- `RepoScanner`: `Tool tool(); List<Finding> scan(Path repoRoot) throws IOException, InterruptedException;`
- `RepoCloner`: `Path clone(String repoUrl) throws IOException; void cleanup(Path dir);`
- `ScanService` runs every `RepoScanner` bean independently; one tool failing never fails the whole scan. Adding a scanner = adding a `@Component`.
