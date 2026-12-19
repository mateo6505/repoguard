// Central configuration for the RepoGuard frontend.
// Set USE_MOCK to false when running against the live Spring Boot backend.

export const USE_MOCK = false;

export const API_BASE_URL = "/api";

export const GITHUB_REPO_REGEX = /^https:\/\/github\.com\/[\w.-]+\/[\w.-]+\/?$/;

export const POLL_INTERVAL_MS = 2000;

export const SEVERITY_ORDER = {
  CRITICAL: 4,
  HIGH: 3,
  MEDIUM: 2,
  LOW: 1
};
