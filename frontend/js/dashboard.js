import { createScan, getScans, requireAuth } from "./api.js";
import { GITHUB_REPO_REGEX } from "./config.js";
import {
  clearError,
  createElement,
  createRepoLink,
  createStatusBadge,
  formatTimestamp,
  initSharedChrome,
  showError
} from "./ui.js";

const DEMO_REPO_URL = "https://github.com/demo-org/vulnerable-java-app";

async function loadRecentScans() {
  const errorBox = document.getElementById("recent-error");
  const loadingBox = document.getElementById("recent-loading");
  const emptyBox = document.getElementById("recent-empty");
  const table = document.getElementById("recent-table");
  const tbody = document.getElementById("recent-tbody");

  clearError(errorBox);

  try {
    const scans = await getScans();
    loadingBox.hidden = true;

    const recent = Array.isArray(scans) ? scans.slice(0, 5) : [];
    if (recent.length === 0) {
      emptyBox.hidden = false;
      table.hidden = true;
      return;
    }

    const rows = recent.map((scan) => {
      const tr = document.createElement("tr");

      const tdRepo = document.createElement("td");
      tdRepo.appendChild(createRepoLink(scan.repoUrl));

      const tdStatus = document.createElement("td");
      tdStatus.appendChild(createStatusBadge(scan.status));

      const tdCount = document.createElement("td");
      tdCount.textContent = String(scan.findingsCount ?? 0);

      const tdCreated = document.createElement("td");
      tdCreated.textContent = formatTimestamp(scan.createdAt);

      const tdAction = document.createElement("td");
      const link = createElement("a", "btn btn-secondary btn-sm", "View Report");
      link.href = `./scan.html?id=${encodeURIComponent(scan.id)}`;
      tdAction.appendChild(link);

      tr.append(tdRepo, tdStatus, tdCount, tdCreated, tdAction);
      return tr;
    });

    tbody.replaceChildren(...rows);
    table.hidden = false;
  } catch (err) {
    loadingBox.hidden = true;
    showError(errorBox, err.message || "Failed to load recent scans.");
  }
}

document.addEventListener("DOMContentLoaded", () => {
  if (!requireAuth()) {
    return;
  }
  initSharedChrome();

  const form = document.getElementById("scan-form");
  const urlInput = document.getElementById("repo-url");
  const submitBtn = document.getElementById("submit-btn");
  const errorBox = document.getElementById("form-error");
  const fillDemoBtn = document.getElementById("fill-demo-btn");

  if (fillDemoBtn) {
    fillDemoBtn.addEventListener("click", () => {
      urlInput.value = DEMO_REPO_URL;
      clearError(errorBox);
      urlInput.focus();
    });
  }

  urlInput.addEventListener("input", () => clearError(errorBox));

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearError(errorBox);

    const repoUrl = urlInput.value.trim();
    if (!GITHUB_REPO_REGEX.test(repoUrl)) {
      showError(
        errorBox,
        "Please enter a valid public GitHub repository URL (example: https://github.com/owner/repo)."
      );
      urlInput.focus();
      return;
    }

    submitBtn.disabled = true;
    submitBtn.textContent = "Starting...";

    try {
      const scan = await createScan(repoUrl);
      window.location.href = `./scan.html?id=${encodeURIComponent(scan.id)}`;
    } catch (err) {
      showError(errorBox, err.message || "Failed to start scan.");
      submitBtn.disabled = false;
      submitBtn.textContent = "Start Scan";
    }
  });

  loadRecentScans();
});
