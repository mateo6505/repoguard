# Branch Guide: `feature/engine-ml`

- **Branch:** `feature/engine-ml`
- **Owner:** TBD
- **Mission:** Implement repository shallow-cloning, SARIF 2.1.0 normalization, Semgrep/Gitleaks/Trivy scanner wrappers, and the FastAPI/scikit-learn CI/CD recommendation service.

## You Own
- `backend/src/main/java/com/repoguard/engine/**`
- `backend/src/test/java/com/repoguard/engine/**`
- `ml-service/**`

## Do NOT Touch
- `backend/src/main/java/com/repoguard/contract/**` or `docs/API_CONTRACT.md`
- Any other `backend/` packages or `frontend/`
- `.github/workflows/**`, `compose.yaml`, or Dockerfiles (Mateo owns DevOps)

## Ordered Tasks
- [ ] **RepoCloner:** shallow clone using JGit or the git CLI (no custom protocol code), configurable temp base dir, size cap, timeout, hooks disabled, no submodules, and `cleanup(Path)`.
- [ ] **SarifParser:** parse SARIF 2.1.0 into `Finding` (level -> severity, file, line, snippet max 500 chars, description); prefer an existing SARIF/JSON library over hand parsing.
- [ ] **Scanners:** implement `SemgrepScanner`, `GitleaksScanner`, and `TrivyScanner` (`RepoScanner` beans) supporting `docker` and `local` modes, SARIF output, timeouts, pinned image versions, Semgrep metrics off, Trivy `fs` with vuln + misconfig scanners (secrets handled by Gitleaks). Category mapping: Gitleaks -> `SECRET`, Semgrep -> `CODE`, Trivy vuln -> `DEPENDENCY`, Trivy misconfig -> `CONFIG`. Verify current CLI flags with `--help`/docs.
- [ ] **ml-service:** FastAPI `/health` and `/recommend`; feature extraction from file paths (manifests, extension counts, Dockerfile, tests dir, existing workflows); scikit-learn classifier; `train/train.py` producing the model; small CSV in `data/`; GitHub Actions YAML templates in `templates/` (e.g. `java-maven`, `java-gradle`, `node-npm`, `python-pip`, `docker-image`, `security-only`); pytest tests; report held-out accuracy honestly in `ml-service/README.md`. (Mateo writes the Dockerfile.)
- [ ] **Stretch:** dedupe findings across tools, custom Semgrep rules, train on real repos.

## Provides / Consumes
- **Provides:** `RepoCloner`, three `RepoScanner` beans, `ml-service`
- **Consumes:** `com.repoguard.contract.*`

## Definition of Done
- Unit/integration tests pass for cloner, SARIF parser, scanners, and `ml-service` (`pytest`).
- `ml-service/README.md` reports held-out accuracy honestly.
- PR opened against `main` with checklist completed.
