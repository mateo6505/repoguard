import { register } from "./api.js";
import { clearError, initSharedChrome, showError } from "./ui.js";

document.addEventListener("DOMContentLoaded", () => {
  initSharedChrome();

  const form = document.getElementById("register-form");
  const nameInput = document.getElementById("display-name");
  const emailInput = document.getElementById("email");
  const passwordInput = document.getElementById("password");
  const registerBtn = document.getElementById("register-btn");
  const errorBox = document.getElementById("register-error");
  const successBox = document.getElementById("register-success");

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearError(errorBox);
    successBox.hidden = true;

    const displayName = nameInput.value.trim();
    const email = emailInput.value.trim();
    const password = passwordInput.value;

    if (!displayName || !email || password.length < 8) {
      showError(errorBox, "Please enter a name, valid email, and a password of at least 8 characters.");
      return;
    }

    registerBtn.disabled = true;
    registerBtn.textContent = "Creating account...";

    try {
      await register(email, password, displayName);
      successBox.textContent = "Account created! Redirecting to login...";
      successBox.hidden = false;
      setTimeout(() => {
        window.location.href = "./login.html";
      }, 900);
    } catch (err) {
      showError(errorBox, err.message || "Registration failed. Please try again.");
      registerBtn.disabled = false;
      registerBtn.textContent = "Create Account";
    }
  });
});
