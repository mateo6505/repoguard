# Branch Guide: `feature/frontend-ui`

- **Branch:** `feature/frontend-ui`
- **Owner:** TBD
- **Mission:** Build the plain HTML/CSS/vanilla JS web UI for authentication, submitting scans, viewing findings, and copying recommended CI/CD pipelines.

## You Own
- `frontend/**`

## Do NOT Touch
- `backend/**` or `ml-service/**`
- `docs/API_CONTRACT.md`
- `.github/workflows/**`, `compose.yaml`, or Dockerfiles (Mateo owns DevOps)

## Ordered Tasks
- [ ] **Mocks & API Client:** create mock JSON in `frontend/mock/` matching `docs/API_CONTRACT.md` (all severities, categories, tools); add `USE_MOCK` in `js/config.js`; make `js/api.js` the **only** file that calls `/api`.
- [ ] **Auth Pages:** `register.html` and `login.html` (store JWT in `sessionStorage`, redirect to `login.html` on `401`).
- [ ] **Dashboard:** `dashboard.html` with new-scan form (client-side GitHub URL validation) and recent scans list.
- [ ] **Scan Detail:** `scan.html?id=` polling every 2 seconds, status steps, per-tool run status, findings table with filters (severity, category, tool) and severity badges. Render all repo-derived text with `textContent` only (never `innerHTML`).
- [ ] **Recommendation Panel:** display template name, confidence, reason, and YAML in `<pre>` with a copy button.
- [ ] **History & Error States:** `history.html` and clear error handling (`FAILED` scan, `400`, `429`, network errors).
- [ ] **Stretch:** export buttons, pass/fail banner, dark mode.

## Provides / Consumes
- **Provides:** Static frontend UI
- **Consumes:** The REST API only

## Definition of Done
- Works end-to-end with `USE_MOCK=true` and against the live backend.
- Zero `innerHTML` usage on repo-derived data.
- PR opened against `main` with checklist completed.
