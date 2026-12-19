import { exportScan, getAiAdvice, getFindings, getRecommendation, getScan, requireAuth } from "./api.js";
import { POLL_INTERVAL_MS, SEVERITY_ORDER, USE_MOCK } from "./config.js";
import {
  clearError,
  createCategoryBadge,
  createElement,
  createRepoLink,
  createSeverityBadge,
  createStatusBadge,
  createToolBadge,
  formatTimestamp,
  initSharedChrome,
  showError
} from "./ui.js";

const STAGE_ORDER = ["QUEUED", "CLONING", "SCANNING", "COMPLETED"];
const DEFAULT_MOCK_ID = "550e8400-e29b-41d4-a716-446655440000";

let activeScanId = null;
let pollTimerId = null;

function updateProgressSteps(status) {
  const stepElements = document.querySelectorAll("#progress-steps .progress-step");
  const currentIndex = STAGE_ORDER.indexOf(status);

  stepElements.forEach((stepEl) => {
    const stage = stepEl.dataset.stage;
    const stageIndex = STAGE_ORDER.indexOf(stage);
    stepEl.classList.remove("is-done", "is-active", "is-failed");

    if (status === "FAILED") {
      if (stage === "QUEUED") {
        stepEl.classList.add("is-failed");
      }
      return;
    }

    if (status === "COMPLETED") {
      stepEl.classList.add("is-done");
      return;
    }

    if (stageIndex < currentIndex) {
      stepEl.classList.add("is-done");
    } else if (stageIndex === currentIndex) {
      stepEl.classList.add("is-active");
    }
  });
}

function renderToolRuns(toolRuns) {
  const section = document.getElementById("tool-runs-section");
  const grid = document.getElementById("tool-runs-grid");

  if (!Array.isArray(toolRuns) || toolRuns.length === 0) {
    section.hidden = true;
    return;
  }

  const cards = toolRuns.map((run) => {
    const card = createElement("div", "tool-run-card");
    const header = createElement("div", "tool-run-header");
    header.appendChild(createToolBadge(run.tool));

    const statusClass =
      run.status === "OK"
        ? "status-completed"
        : run.status === "FAILED"
        ? "status-failed"
        : "status-queued";
    header.appendChild(createElement("span", `badge ${statusClass}`, run.status));

    const meta = createElement(
      "div",
      "meta-text",
      run.durationMs != null ? `Duration: ${run.durationMs} ms` : "Duration: —"
    );
    card.append(header, meta);

    if (run.error) {
      card.appendChild(createElement("p", "tool-run-error", run.error));
    }
    return card;
  });

  grid.replaceChildren(...cards);
  section.hidden = false;
}

function renderScanHeader(scan) {
  const repoTitle = document.getElementById("repo-title");
  repoTitle.replaceChildren(createRepoLink(scan.repoUrl));

  document.getElementById("scan-id-text").textContent = `Scan ID: ${scan.id}`;
  document.getElementById("scan-status-slot").replaceChildren(createStatusBadge(scan.status));
  document.getElementById("created-at").textContent = formatTimestamp(scan.createdAt);
  document.getElementById("finished-at").textContent = formatTimestamp(scan.finishedAt);
  document.getElementById("findings-count").textContent = String(scan.findingsCount ?? 0);

  updateProgressSteps(scan.status);
  renderToolRuns(scan.toolRuns);

  const isCompleted = scan.status === "COMPLETED";
  document.getElementById("export-json-btn").disabled = !isCompleted;
  document.getElementById("export-sarif-btn").disabled = !isCompleted;

  const failureBox = document.getElementById("scan-failure-box");
  if (scan.status === "FAILED") {
    showError(failureBox, scan.error || "The scan failed due to an unexpected backend error.");
  } else {
    clearError(failureBox);
  }
}

function renderSeveritySummary(allFindings) {
  const counts = { CRITICAL: 0, HIGH: 0, MEDIUM: 0, LOW: 0 };
  allFindings.forEach((item) => {
    if (Object.prototype.hasOwnProperty.call(counts, item.severity)) {
      counts[item.severity] += 1;
    }
  });

  document.getElementById("count-critical").textContent = String(counts.CRITICAL);
  document.getElementById("count-high").textContent = String(counts.HIGH);
  document.getElementById("count-medium").textContent = String(counts.MEDIUM);
  document.getElementById("count-low").textContent = String(counts.LOW);

  const banner = document.getElementById("gate-banner");
  if (counts.CRITICAL === 0 && counts.HIGH === 0) {
    banner.className = "alert alert-success";
    banner.textContent = "Security Check Passed — No Critical or High severity findings detected.";
  } else {
    banner.className = "alert alert-warning";
    banner.textContent = `Security Check Warning — Found ${counts.CRITICAL} Critical and ${counts.HIGH} High severity issue(s).`;
  }
}

function renderRecommendation(data) {
  const card = document.getElementById("recommendation-card");
  const recs = data && Array.isArray(data.recommendations) ? data.recommendations : [];
  if (recs.length === 0) {
    card.hidden = true;
    return;
  }

  const top = recs[0];
  document.getElementById("rec-name").textContent = top.name || top.templateId || "Recommended Pipeline";
  const pct = typeof top.confidence === "number" ? `${Math.round(top.confidence * 100)}% confidence` : "";
  document.getElementById("rec-confidence").textContent = pct;
  document.getElementById("rec-reason").textContent = top.reason || "";
  document.getElementById("rec-yaml").textContent = top.yaml || "";
  card.hidden = false;
}

function renderFindingsTable(findings, sortDirection) {
  const tbody = document.getElementById("findings-tbody");
  const emptyState = document.getElementById("findings-empty");
  const table = document.getElementById("findings-table");

  const sorted = [...findings].sort((a, b) => {
    const scoreA = SEVERITY_ORDER[a.severity] || 0;
    const scoreB = SEVERITY_ORDER[b.severity] || 0;
    return sortDirection === "asc" ? scoreA - scoreB : scoreB - scoreA;
  });

  if (sorted.length === 0) {
    tbody.replaceChildren();
    table.hidden = true;
    emptyState.hidden = false;
    return;
  }

  table.hidden = false;
  emptyState.hidden = true;

  const rows = sorted.map((finding) => {
    const tr = document.createElement("tr");

    const tdSeverity = document.createElement("td");
    tdSeverity.appendChild(createSeverityBadge(finding.severity));

    const tdTool = document.createElement("td");
    tdTool.appendChild(createToolBadge(finding.tool));

    const tdRule = document.createElement("td");
    tdRule.appendChild(createElement("code", "rule-id", finding.ruleId));

    const tdCategory = document.createElement("td");
    tdCategory.appendChild(createCategoryBadge(finding.category));

    const tdFile = document.createElement("td");
    tdFile.appendChild(createElement("code", "file-path", finding.file));

    const tdLine = document.createElement("td");
    tdLine.className = "line-col";
    tdLine.textContent = finding.line != null ? String(finding.line) : "—";

    const tdTitle = document.createElement("td");
    const titleEl = createElement("div", "finding-title", finding.title);
    const descEl = createElement("p", "finding-desc", finding.description);
    tdTitle.append(titleEl, descEl);

    const tdSnippet = document.createElement("td");
    const pre = document.createElement("pre");
    pre.className = "code-snippet";
    pre.appendChild(createElement("code", "", finding.snippet || "—"));
    tdSnippet.appendChild(pre);

    tr.append(tdSeverity, tdTool, tdRule, tdCategory, tdFile, tdLine, tdTitle, tdSnippet);
    return tr;
  });

  tbody.replaceChildren(...rows);
}

async function loadFilteredFindings() {
  const severity = document.getElementById("filter-severity").value;
  const category = document.getElementById("filter-category").value;
  const tool = document.getElementById("filter-tool").value;
  const sortDirection = document.getElementById("sort-severity").value;
  const pageError = document.getElementById("page-error");

  try {
    const filtered = await getFindings(activeScanId, { severity, category, tool });
    renderFindingsTable(filtered, sortDirection);
  } catch (err) {
    showError(pageError, err.message || "Failed to load findings.");
  }
}

async function loadCompletedResults() {
  const resultsSection = document.getElementById("results-section");
  const allFindings = await getFindings(activeScanId);
  renderSeveritySummary(allFindings);
  resultsSection.hidden = false;

  await Promise.all([
    loadFilteredFindings(),
    getRecommendation(activeScanId)
      .then(renderRecommendation)
      .catch(() => {
        // Recommendation is optional if ML service is unavailable.
      })
  ]);
}

function stopPolling() {
  if (pollTimerId !== null) {
    clearTimeout(pollTimerId);
    pollTimerId = null;
  }
}

async function pollScan() {
  const pageError = document.getElementById("page-error");
  clearError(pageError);

  try {
    const scan = await getScan(activeScanId);
    renderScanHeader(scan);

    if (scan.status === "COMPLETED") {
      stopPolling();
      await loadCompletedResults();
      return;
    }

    if (scan.status === "FAILED") {
      stopPolling();
      return;
    }

    pollTimerId = setTimeout(pollScan, POLL_INTERVAL_MS);
  } catch (err) {
    stopPolling();
    showError(pageError, err.message || "Unable to fetch scan status.");
  }
}

document.addEventListener("DOMContentLoaded", () => {
  if (!requireAuth()) {
    return;
  }
  initSharedChrome();

  const params = new URLSearchParams(window.location.search);
  const requestedId = params.get("id");
  const pageError = document.getElementById("page-error");

  if (!requestedId) {
    if (USE_MOCK) {
      activeScanId = DEFAULT_MOCK_ID;
    } else {
      showError(pageError, "Missing scan ID in the URL. Start a scan from the dashboard.");
      document.getElementById("repo-title").textContent = "Scan not specified";
      return;
    }
  } else {
    activeScanId = requestedId;
  }

  document.getElementById("filter-severity").addEventListener("change", loadFilteredFindings);
  document.getElementById("filter-category").addEventListener("change", loadFilteredFindings);
  document.getElementById("filter-tool").addEventListener("change", loadFilteredFindings);
  document.getElementById("sort-severity").addEventListener("change", loadFilteredFindings);

  const askAiBtn = document.getElementById("ask-ai-btn");
  if (askAiBtn) {
    askAiBtn.addEventListener("click", async () => {
      if (!activeScanId) return;
      const out = document.getElementById("ai-advice-output");
      askAiBtn.disabled = true;
      askAiBtn.textContent = "Analyzing...";
      try {
        const res = await getAiAdvice(activeScanId);
        out.textContent = res.advice || "No advice returned.";
        out.hidden = false;
      } catch (err) {
        out.textContent = err.message || "Failed to get AI advice.";
        out.hidden = false;
      } finally {
        askAiBtn.disabled = false;
        askAiBtn.textContent = "Ask AI for Security Advice";
      }
    });
  }

  const copyBtn = document.getElementById("copy-yaml-btn");
  copyBtn.addEventListener("click", async () => {
    const yamlText = document.getElementById("rec-yaml").textContent;
    if (!yamlText) {
      return;
    }
    try {
      await navigator.clipboard.writeText(yamlText);
      copyBtn.textContent = "Copied!";
      setTimeout(() => {
        copyBtn.textContent = "Copy YAML";
      }, 1500);
    } catch {
      showError(pageError, "Could not copy YAML to clipboard.");
    }
  });

  document.getElementById("export-json-btn").addEventListener("click", async () => {
    try {
      await exportScan(activeScanId, "json");
    } catch (err) {
      showError(pageError, err.message || "JSON export failed.");
    }
  });

  document.getElementById("export-sarif-btn").addEventListener("click", async () => {
    try {
      await exportScan(activeScanId, "sarif");
    } catch (err) {
      showError(pageError, err.message || "SARIF export failed.");
    }
  });

  pollScan();
});
