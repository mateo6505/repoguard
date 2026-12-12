# Branch Guide: `feature/backend-api`

- **Branch:** `feature/backend-api`
- **Owner:** TBD
- **Mission:** Build the Spring Boot REST API, PostgreSQL persistence with Flyway, JWT authentication, async scan orchestration, and the `ml-service` client.

## You Own
- Everything under `backend/` **except** `engine/` and `contract/`
- `backend/src/main/resources/**` (including `db/migration/**`)
- Matching tests under `backend/src/test/java/com/repoguard/` (except `engine/` and `contract/`)

## Do NOT Touch
- `backend/src/main/java/com/repoguard/contract/**` or `docs/API_CONTRACT.md`
- `backend/src/main/java/com/repoguard/engine/**`
- `ml-service/**` or `frontend/**`
- `.github/workflows/**`, `compose.yaml`, or Dockerfiles (Mateo owns DevOps)

## Ordered Tasks
- [ ] **Database & Entities:** Flyway `V1__init.sql` (`users`, `scans`, `findings`, `tool_runs`; index on `findings.scan_id`), JPA entities, and Spring Data repositories.
- [ ] **Auth:** `/api/auth/register`, `/api/auth/login`, `/api/users/me` per contract using Spring Security's built-in JWT support and BCrypt (no custom crypto); ownership checks (`USER` sees own scans, `ADMIN` sees all).
- [ ] **Scan API & Orchestration:** `ScanService` with async execution (`CLONING` -> `SCANNING` -> persist findings & tool runs -> `COMPLETED`/`FAILED`, cleanup in `finally`); GitHub URL validation; per-user rate limit using an existing library (e.g., Bucket4j). Use `@Profile("stub")` fake beans in `scan/stub/` until `engine-ml` lands.
- [ ] **ML Client:** `recommendation` client calling `ml-service` (`POST /recommend`), storing the JSON on the scan, and serving `GET /api/scans/{id}/recommendation`.
- [ ] **API Polish:** springdoc Swagger UI and global exception handler returning `{"error": "..."}` with 400/401/403/404/429.
- [ ] **Tests:** integration tests using Testcontainers (PostgreSQL).

## Provides / Consumes
- **Provides:** The REST API
- **Consumes:** `RepoCloner`, `RepoScanner` beans, `ml-service`

## Definition of Done
- `./mvnw verify` passes with Testcontainers.
- All endpoints match `docs/API_CONTRACT.md`.
- PR opened against `main` with checklist completed.
