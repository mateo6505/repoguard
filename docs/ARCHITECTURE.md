# Architecture

## Tech Stack
- **Java:** 21
- **Spring Boot:** 4.2.0
- **Database:** PostgreSQL 16 (Flyway migrations)
- **ML Service:** Python 3.11+ / FastAPI / scikit-learn
- **Frontend:** Plain HTML / CSS / Vanilla JS served by nginx

## Components
1. **Frontend (nginx):** static HTML/CSS/JS; proxies `/api` to the backend.
2. **Backend (Spring Boot):** auth, scan orchestration, persistence, REST API, ML client.
3. **PostgreSQL:** stores users, scans, findings, and tool runs.
4. **Scanner CLIs:** Semgrep (SAST/code), Gitleaks (secrets), Trivy (dependencies & IaC/Dockerfile misconfig).
5. **ML Service (FastAPI):** inspects repo file structure + finding summary and recommends a GitHub Actions pipeline template.

## Data Flow
1. User registers/logs in and receives a JWT bearer token.
2. User submits `POST /api/scans` with a public GitHub URL.
3. Backend validates URL, rate-limits, creates `Scan` (`QUEUED`), and runs asynchronously:
   - `CLONING`: `RepoCloner` shallow-clones the repo to a temp directory.
   - `SCANNING`: `ScanService` runs each `RepoScanner` bean independently; one tool failing never fails the whole scan.
   - **One** `SarifParser` normalizes SARIF 2.1.0 output from all three tools into `Finding` records.
   - Findings and tool runs are saved to PostgreSQL; temp directory is deleted in `finally`.
   - `COMPLETED`: backend calls `ml-service` (`POST /recommend`) and stores the pipeline recommendation on the scan.
4. Frontend polls `GET /api/scans/{id}` and displays findings + recommended CI/CD YAML.

## Key Decisions
- **One SARIF parser:** all three tools emit SARIF; one `SarifParser` normalizes everything.
- **Tool execution mode:** `docker` (dev: `docker run --rm` per tool with the repo mounted read-only) or `local` (prod: CLIs installed in the backend image). Never execute anything from the scanned repo; tools only read files.
- **Auth:** email + password, BCrypt, JWT bearer tokens via Spring Security OAuth2 resource server. Users see only their own scans; `ADMIN` sees all.
- **Security rules:**
  - Only allow `^https://github\.com/[\w.-]+/[\w.-]+/?$` URLs (anti-SSRF).
  - Enforce repo size cap, process timeouts, and temp dir cleanup in `finally`.
  - Frontend renders repo-derived text with `textContent` only (never `innerHTML`).
  - Per-user rate limit on scan creation (`429` when exceeded).
- **ML:** small scikit-learn classifier (decision tree or random forest) over file-structure features -> pipeline template ID. Held-out accuracy must be reported honestly in `ml-service/README.md`.
