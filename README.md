# RepoGuard

A web application that scans public GitHub repositories using **Semgrep**, **Gitleaks**, and **Trivy**, normalizes their SARIF output into a unified `Finding` model in PostgreSQL, and recommends a GitHub Actions CI/CD pipeline using a scikit-learn ML service.

## Quick Start (Dev)

1. Copy `.env.example` to `.env` and set `JWT_SECRET`.
2. Start PostgreSQL: `docker compose up -d postgres`
3. Run the backend: `cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`

## Documentation

- [AGENTS.md](AGENTS.md) — rules for AI assistants
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — system design & security rules
- [docs/API_CONTRACT.md](docs/API_CONTRACT.md) — **FROZEN** REST & Java contracts
- [docs/CONVENTIONS.md](docs/CONVENTIONS.md) — naming, git, and code conventions
- [docs/WORKFLOW.md](docs/WORKFLOW.md) — branching, PRs, and team workflow
