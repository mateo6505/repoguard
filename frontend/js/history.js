import { getScans, requireAuth } from "./api.js";
import {
  clearError,
  createElement,
  createRepoLink,
  createStatusBadge,
  formatTimestamp,
  initSharedChrome,
  showError
} from "./ui.js";

async function loadHistory() {
  const errorBox = document.getElementById("history-error");
  const loadingBox = document.getElementById("history-loading");
  const emptyBox = document.getElementById("history-empty");
  const table = document.getElementById("history-table");
  const tbody = document.getElementById("history-tbody");

  clearError(errorBox);
  loadingBox.hidden = false;
  emptyBox.hidden = true;
  table.hidden = true;

  try {
    const scans = await getScans();
    loadingBox.hidden = true;

    if (!Array.isArray(scans) || scans.length === 0) {
      emptyBox.hidden = false;
      tbody.replaceChildren();
      return;
    }

    const rows = scans.map((scan) => {
      const tr = document.createElement("tr");

      const tdRepo = document.createElement("td");
      tdRepo.appendChild(createRepoLink(scan.repoUrl));

      const tdStatus = document.createElement("td");
      tdStatus.appendChild(createStatusBadge(scan.status));

      const tdCount = document.createElement("td");
      tdCount.textContent = String(scan.findingsCount ?? 0);

      const tdCreated = document.createElement("td");
      tdCreated.textContent = formatTimestamp(scan.createdAt);

      const tdFinished = document.createElement("td");
      tdFinished.textContent = formatTimestamp(scan.finishedAt);

      const tdAction = document.createElement("td");
      const viewLink = createElement("a", "btn btn-secondary btn-sm", "View Report");
      viewLink.href = `./scan.html?id=${encodeURIComponent(scan.id)}`;
      tdAction.appendChild(viewLink);

      tr.append(tdRepo, tdStatus, tdCount, tdCreated, tdFinished, tdAction);
      return tr;
    });

    tbody.replaceChildren(...rows);
    table.hidden = false;
  } catch (err) {
    loadingBox.hidden = true;
    showError(errorBox, err.message || "Failed to load scan history.");
  }
}

document.addEventListener("DOMContentLoaded", () => {
  if (!requireAuth()) {
    return;
  }
  initSharedChrome();

  const refreshBtn = document.getElementById("refresh-btn");
  if (refreshBtn) {
    refreshBtn.addEventListener("click", loadHistory);
  }

  loadHistory();
});
