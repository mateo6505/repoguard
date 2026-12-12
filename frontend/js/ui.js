import { getCurrentUser, logout } from "./api.js";
import { GITHUB_REPO_REGEX, USE_MOCK } from "./config.js";

const THEME_STORAGE_KEY = "repoguard_theme";

export function isSafeGithubUrl(url) {
  return typeof url === "string" && GITHUB_REPO_REGEX.test(url.trim());
}

/**
 * Creates a DOM element using textContent only.
 */
export function createElement(tag, className = "", text = "") {
  const el = document.createElement(tag);
  if (className) {
    el.className = className;
  }
  if (text !== undefined && text !== null && text !== "") {
    el.textContent = String(text);
  }
  return el;
}

export function createRepoLink(repoUrl) {
  if (isSafeGithubUrl(repoUrl)) {
    const link = createElement("a", "repo-link", repoUrl);
    link.href = repoUrl.trim();
    link.target = "_blank";
    link.rel = "noopener noreferrer";
    return link;
  }
  return createElement("span", "repo-text", repoUrl || "Unknown repository");
}

export function createSeverityBadge(severity) {
  const normalized = (severity || "LOW").toLowerCase();
  return createElement("span", `badge severity-${normalized}`, severity || "LOW");
}

export function createStatusBadge(status) {
  const normalized = (status || "QUEUED").toLowerCase();
  return createElement("span", `badge status-${normalized}`, status || "QUEUED");
}

export function createCategoryBadge(category) {
  const normalized = (category || "CODE").toLowerCase();
  return createElement("span", `badge category-${normalized}`, category || "CODE");
}

export function createToolBadge(tool) {
  const normalized = (tool || "SEMGREP").toLowerCase();
  return createElement("span", `badge tool-${normalized}`, tool || "SEMGREP");
}

export function formatTimestamp(isoString) {
  if (!isoString) {
    return "—";
  }
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) {
    return isoString;
  }
  return date.toLocaleString(undefined, {
    year: "numeric",
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit"
  });
}

export function showError(container, message) {
  if (!container) {
    return;
  }
  container.textContent = message;
  container.hidden = false;
}

export function clearError(container) {
  if (!container) {
    return;
  }
  container.textContent = "";
  container.hidden = true;
}

export function initSharedChrome() {
  const modeBadge = document.getElementById("mode-badge");
  if (modeBadge) {
    modeBadge.textContent = USE_MOCK ? "Mock Mode" : "Live API";
    modeBadge.className = USE_MOCK ? "mode-pill mode-mock" : "mode-pill mode-live";
  }

  const user = getCurrentUser();
  const userNameEl = document.getElementById("nav-user-name");
  if (userNameEl && user) {
    userNameEl.textContent = user.displayName || user.email || "User";
  }

  const logoutBtn = document.getElementById("logout-btn");
  if (logoutBtn) {
    logoutBtn.addEventListener("click", logout);
  }

  const savedTheme = localStorage.getItem(THEME_STORAGE_KEY);
  if (savedTheme === "dark") {
    document.documentElement.setAttribute("data-theme", "dark");
  }

  const themeToggle = document.getElementById("theme-toggle");
  if (themeToggle) {
    const updateLabel = () => {
      const isDark = document.documentElement.getAttribute("data-theme") === "dark";
      themeToggle.textContent = isDark ? "Light Mode" : "Dark Mode";
      themeToggle.setAttribute("aria-pressed", String(isDark));
    };
    updateLabel();

    themeToggle.addEventListener("click", () => {
      const isDark = document.documentElement.getAttribute("data-theme") === "dark";
      if (isDark) {
        document.documentElement.removeAttribute("data-theme");
        localStorage.setItem(THEME_STORAGE_KEY, "light");
      } else {
        document.documentElement.setAttribute("data-theme", "dark");
        localStorage.setItem(THEME_STORAGE_KEY, "dark");
      }
      updateLabel();
    });
  }
}
