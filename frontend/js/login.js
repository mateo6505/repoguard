import { login } from "./api.js";
import { clearError, initSharedChrome, showError } from "./ui.js";

document.addEventListener("DOMContentLoaded", () => {
  initSharedChrome();

  const form = document.getElementById("login-form");
  const emailInput = document.getElementById("email");
  const passwordInput = document.getElementById("password");
  const loginBtn = document.getElementById("login-btn");
  const errorBox = document.getElementById("login-error");

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearError(errorBox);

    const email = emailInput.value.trim();
    const password = passwordInput.value;

    if (!email || !password) {
      showError(errorBox, "Please enter both email and password.");
      return;
    }

    loginBtn.disabled = true;
    loginBtn.textContent = "Signing in...";

    try {
      await login(email, password);
      window.location.href = "./dashboard.html";
    } catch (err) {
      showError(errorBox, err.message || "Login failed. Please check your credentials.");
      loginBtn.disabled = false;
      loginBtn.textContent = "Sign In";
    }
  });
});
