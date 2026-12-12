# Team Workflow

## Branches
- `main` — protected integration branch (owned by Mateo).
- `feature/engine-ml` — scanners, SARIF parser, repo cloner, `ml-service`.
- `feature/backend-api` — Spring Boot API, auth, DB, scan orchestration.
- `feature/frontend-ui` — HTML/CSS/JS UI.

## Daily Rules
1. Work **only** on your assigned branch and **only** inside your owned paths.
2. Rebase on `main` daily: `git fetch origin && git rebase origin/main`.
3. Merge to `main` **only** via Pull Request reviewed by Mateo after CI passes.
4. Recommended merge order: `engine-ml` -> `backend-api` -> `frontend-ui`.

## Working Independently (Stubs & Mocks)
- **Backend:** until `engine-ml` lands, use `@Profile("stub")` fake beans in `scan/stub/`.
- **Frontend:** until `backend-api` lands, set `USE_MOCK=true` in `js/config.js` and use `frontend/mock/`.

## Scope Guardrails
- **Cut list (if time runs short):** SARIF export, history page, ML tuning.
- **Never cut:** login, scan flow, Postgres, all three tools, findings dashboard.
- **DevOps:** `.github/workflows`, Dockerfiles, `compose.yaml` services, and branch protection belong to Mateo on `main`. Branch owners never touch those.
