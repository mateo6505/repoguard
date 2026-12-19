import { API_BASE_URL, USE_MOCK } from "./config.js";

const TOKEN_KEY = "repoguard_token";
const USER_KEY = "repoguard_user";
const MOCK_SCANS_KEY = "repoguard_mock_scans";
const MOCK_STAGES = ["QUEUED", "CLONING", "SCANNING", "COMPLETED"];

export class ApiError extends Error {
  constructor(message, status = 0) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

export function getToken() {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function getCurrentUser() {
  try {
    const raw = sessionStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveAuthSession(accessToken, user) {
  sessionStorage.setItem(TOKEN_KEY, accessToken);
  sessionStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function clearAuthSession() {
  sessionStorage.removeItem(TOKEN_KEY);
  sessionStorage.removeItem(USER_KEY);
}

export function requireAuth() {
  if (USE_MOCK && !getToken()) {
    // Provide a convenient demo session if someone opens dashboard.html directly in mock mode.
    saveAuthSession("mock-jwt-token", {
      id: "00000000-0000-4000-8000-000000000001",
      email: "student@repoguard.local",
      displayName: "Demo Student",
      role: "USER"
    });
    return true;
  }

  if (!getToken()) {
    window.location.href = "./login.html";
    return false;
  }
  return true;
}

export function logout() {
  clearAuthSession();
  window.location.href = "./login.html";
}

function redirectToLoginOn401() {
  clearAuthSession();
  const path = window.location.pathname;
  if (!path.endsWith("/login.html") && !path.endsWith("/register.html")) {
    window.location.href = "./login.html";
  }
}

async function fetchJson(url, options = {}, requiresAuth = false) {
  const headers = { ...(options.headers || {}) };
  if (requiresAuth) {
    const token = getToken();
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }
  }

  let response;
  try {
    response = await fetch(url, { ...options, headers });
  } catch {
    throw new ApiError(
      "Could not connect to the RepoGuard server. Please check that the backend is running.",
      0
    );
  }

  if (response.status === 401 && requiresAuth) {
    redirectToLoginOn401();
    throw new ApiError("Your session has expired. Please log in again.", 401);
  }

  let data = null;
  const contentType = response.headers.get("content-type") || "";
  if (contentType.includes("application/json")) {
    try {
      data = await response.json();
    } catch {
      data = null;
    }
  }

  if (!response.ok) {
    const serverMessage = data && typeof data.error === "string" ? data.error : null;
    if (response.status === 400) {
      throw new ApiError(serverMessage || "Invalid input. Please check your request.", 400);
    }
    if (response.status === 403) {
      throw new ApiError(serverMessage || "You do not have permission to access this resource.", 403);
    }
    if (response.status === 404) {
      throw new ApiError(serverMessage || "Requested resource was not found.", 404);
    }
    if (response.status === 429) {
      throw new ApiError(
        serverMessage || "Rate limit exceeded. Please wait a moment before trying again.",
        429
      );
    }
    throw new ApiError(serverMessage || `Server error (HTTP ${response.status}).`, response.status);
  }

  return data;
}

function loadMockSessionScans() {
  try {
    const raw = sessionStorage.getItem(MOCK_SCANS_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

function saveMockSessionScans(scans) {
  try {
    sessionStorage.setItem(MOCK_SCANS_KEY, JSON.stringify(scans));
  } catch {
    // Ignore storage errors.
  }
}

function generateMockUuid() {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return "mock-" + Date.now() + "-" + Math.random().toString(16).slice(2, 10);
}

export async function register(email, password, displayName) {
  if (USE_MOCK) {
    return {
      id: generateMockUuid(),
      email,
      displayName,
      role: "USER"
    };
  }

  return fetchJson(`${API_BASE_URL}/auth/register`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password, displayName })
  });
}

export async function login(email, password) {
  if (USE_MOCK) {
    const mockUser = {
      id: "00000000-0000-4000-8000-000000000001",
      email,
      displayName: email.split("@")[0] || "Student",
      role: "USER"
    };
    const mockToken = "mock-jwt-token";
    saveAuthSession(mockToken, mockUser);
    return {
      accessToken: mockToken,
      expiresInSeconds: 3600,
      user: mockUser
    };
  }

  const result = await fetchJson(`${API_BASE_URL}/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password })
  });
  saveAuthSession(result.accessToken, result.user);
  return result;
}

export async function getMe() {
  if (USE_MOCK) {
    return getCurrentUser();
  }
  return fetchJson(`${API_BASE_URL}/users/me`, {}, true);
}

export async function createScan(repoUrl) {
  if (USE_MOCK) {
    const newScan = {
      id: generateMockUuid(),
      repoUrl,
      status: "QUEUED",
      createdAt: new Date().toISOString(),
      finishedAt: null,
      findingsCount: 0,
      error: null,
      toolRuns: [
        { tool: "SEMGREP", status: "SKIPPED", durationMs: 0, error: null },
        { tool: "GITLEAKS", status: "SKIPPED", durationMs: 0, error: null },
        { tool: "TRIVY", status: "SKIPPED", durationMs: 0, error: null }
      ],
      _mockStep: 0
    };
    const existing = loadMockSessionScans();
    existing.unshift(newScan);
    saveMockSessionScans(existing);

    const { _mockStep, ...publicScan } = newScan;
    return publicScan;
  }

  return fetchJson(
    `${API_BASE_URL}/scans`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ repoUrl })
    },
    true
  );
}

export async function getScans() {
  if (USE_MOCK) {
    const baseScan = await fetchJson("./mock/scan.json");
    const sessionScans = loadMockSessionScans().map(({ _mockStep, ...scan }) => scan);
    const combined = [...sessionScans, baseScan];
    combined.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
    return combined;
  }

  return fetchJson(`${API_BASE_URL}/scans`, {}, true);
}

export async function getScan(id) {
  if (USE_MOCK) {
    const sessionScans = loadMockSessionScans();
    const index = sessionScans.findIndex((item) => item.id === id);

    if (index !== -1) {
      const entry = sessionScans[index];
      const nextStep = Math.min((entry._mockStep || 0) + 1, MOCK_STAGES.length - 1);
      entry._mockStep = nextStep;
      entry.status = MOCK_STAGES[nextStep];

      if (entry.status === "COMPLETED") {
        const mockFindings = await fetchJson("./mock/findings.json");
        entry.finishedAt = new Date().toISOString();
        entry.findingsCount = mockFindings.length;
        entry.toolRuns = [
          { tool: "SEMGREP", status: "OK", durationMs: 3920, error: null },
          { tool: "GITLEAKS", status: "OK", durationMs: 1410, error: null },
          { tool: "TRIVY", status: "OK", durationMs: 5210, error: null }
        ];
      }

      sessionScans[index] = entry;
      saveMockSessionScans(sessionScans);

      const { _mockStep, ...publicScan } = entry;
      return publicScan;
    }

    const baseScan = await fetchJson("./mock/scan.json");
    if (!id || id === baseScan.id) {
      return baseScan;
    }

    throw new ApiError("Scan not found.", 404);
  }

  return fetchJson(`${API_BASE_URL}/scans/${encodeURIComponent(id)}`, {}, true);
}

export async function getFindings(scanId, filters = {}) {
  const severity = filters.severity || "";
  const category = filters.category || "";
  const tool = filters.tool || "";

  if (USE_MOCK) {
    const findings = await fetchJson("./mock/findings.json");
    return findings
      .map((finding) => ({
        ...finding,
        scanId: scanId || finding.scanId
      }))
      .filter((finding) => {
        if (severity && finding.severity !== severity) {
          return false;
        }
        if (category && finding.category !== category) {
          return false;
        }
        if (tool && finding.tool !== tool) {
          return false;
        }
        return true;
      });
  }

  const params = new URLSearchParams();
  params.set("severity", severity);
  params.set("category", category);
  params.set("tool", tool);

  return fetchJson(
    `${API_BASE_URL}/scans/${encodeURIComponent(scanId)}/findings?${params.toString()}`,
    {},
    true
  );
}

export async function getRecommendation(scanId) {
  if (USE_MOCK) {
    return fetchJson("./mock/recommendation.json");
  }
  return fetchJson(`${API_BASE_URL}/scans/${encodeURIComponent(scanId)}/recommendation`, {}, true);
}

function triggerBlobDownload(blob, filename) {
  const objectUrl = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = objectUrl;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(objectUrl);
}

export async function exportScan(scanId, format) {
  const safeFormat = format === "sarif" ? "sarif" : "json";

  if (USE_MOCK) {
    const scan = await getScan(scanId);
    const findings = await getFindings(scanId);
    const payload = { scan, findings };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
    triggerBlobDownload(blob, `repoguard-${scan.id}.${safeFormat}.json`);
    return;
  }

  const token = getToken();
  const headers = token ? { Authorization: `Bearer ${token}` } : {};
  let response;
  try {
    response = await fetch(
      `${API_BASE_URL}/scans/${encodeURIComponent(scanId)}/export?format=${encodeURIComponent(safeFormat)}`,
      { headers }
    );
  } catch {
    throw new ApiError("Could not connect to the RepoGuard server to export the report.", 0);
  }

  if (response.status === 401) {
    redirectToLoginOn401();
    throw new ApiError("Your session has expired. Please log in again.", 401);
  }

  if (!response.ok) {
    throw new ApiError(`Export failed (HTTP ${response.status}).`, response.status);
  }

  const blob = await response.blob();
  triggerBlobDownload(blob, `repoguard-${scanId}.${safeFormat}.json`);
}

export async function getAiAdvice(scanId) {
  if (USE_MOCK) {
    return {
      advice:
        "1. Security Posture: Mock mode is active. Switch USE_MOCK to false in js/config.js to get live Gemini advice.\n" +
        "2. Top Fixes:\n- Rotate any exposed secrets and move them to environment variables.\n- Update vulnerable dependencies.\n" +
        "3. CI/CD: Run Semgrep, Gitleaks, and Trivy on every Pull Request."
    };
  }
  return fetchJson(
    `${API_BASE_URL}/scans/${encodeURIComponent(scanId)}/ai-advice`,
    { method: "POST" },
    true
  );
}
