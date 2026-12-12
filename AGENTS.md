# AGENTS.md — Read This First

**RepoGuard** is a web app where users register/log in and submit a public GitHub repository URL. The backend shallow-clones the repo and runs three existing open-source scanners (Semgrep, Gitleaks, Trivy). Their SARIF output is normalized into one `Finding` model, stored in PostgreSQL, and displayed in a dashboard. A small scikit-learn ML service inspects the repo's file structure and recommends a GitHub Actions CI/CD pipeline.

## Mandatory Rules for Every AI Assistant

1. **Check your branch first:** run `git branch --show-current`.
2. **Read your assignment:** read `docs/branches/<name without "feature/">.md`. That file defines what you own and what you must build.
3. **Read the four core docs:**
   - `docs/ARCHITECTURE.md`
   - `docs/API_CONTRACT.md`
   - `docs/CONVENTIONS.md`
   - `docs/WORKFLOW.md`
4. **Stay in your lane:** edit **ONLY** files in your owned paths.
5. **Never touch frozen contracts:** never modify `backend/src/main/java/com/repoguard/contract/` or `docs/API_CONTRACT.md`. If you believe the contract is wrong, **stop** and tell the human.
6. **Never guess:** if something is unclear, ask the human instead of inventing requirements.
7. **Keep it clear:** give complete files with their paths; the human is a first-year student, so keep explanations simple.
