// Handles user login by sending email and password to the backend,
// storing JWT token in localStorage, and redirecting based on role.

document.addEventListener("DOMContentLoaded", function () {
  //Run this only after the DOM has fully loaded.
  const form = document.querySelector("form");
  if (!form) return; //Safety check: if no <form> is found, exit.

  const submitBtn = form.querySelector('button[type="submit"]');   //Reference to the login button (so we can disable/update it).

  //Prevent the default form submission (no page reload).
  form.addEventListener("submit", async function (e) {
    e.preventDefault();

  //Read input values and ensure both fields are filled.
  const email = document.getElementById("email").value.trim();
  const password = document.getElementById("password").value.trim();
  if (!email || !password) return alert("Please enter email and password.");

  //Temporarily disable the button and show loading state.
    try {
      submitBtn.disabled = true;
      submitBtn.textContent = "Signing in...";

  //Send a POST request with email + password as JSON.
      const response = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, password }),
      });

  //Handle unauthorized cases separately (wrong credentials).
      if (response.status === 401 || response.status === 403) {
        const txt = await response.text();
        alert("Login failed (unauthorized): " + (txt || "Invalid credentials."));
        return;
      }

  //For any other error (server error, bad request).
      if (!response.ok) {
        const errTxt = await response.text();
        alert("Login failed: " + (errTxt || `${response.status} ${response.statusText}`));
        return;
      }

  //Try to read token from JSON response, otherwise fallback to plain text.
      const ct = (response.headers.get("content-type") || "").toLowerCase();
      let token = "";
      if (ct.includes("application/json")) {
        const data = await response.json();
        token = (data.token || data.accessToken || "").trim();
      } else {
        token = (await response.text()).trim();
      }

    //Token is mandatory to continue.
      if (!token) return alert("Login failed: Token not received.");

      // Store token(with two keys for compatibility)
      //Save token and user email into browser localStorage.
      localStorage.setItem("token", token);
      localStorage.setItem("jwtToken", token);
      localStorage.setItem("email", email);

      //If admin, redirect to admin dashboard.
      const role = getRoleFromJwt(token); // "ADMIN" or "USER"
      if (role === "ADMIN" || email.toLowerCase() === "admin@pensiontool.com") {
        window.location.replace("admin-dashboard.html");
        return;
      }

      //Otherwise, redirect to normal profile page.
      window.location.replace("profile.html");
      return;

    //Catch network/JS errors and notify user. 
    } catch (err) {
      console.error("Error during login request:", err);
      alert("Network or server error while logging in. Please try again.");
    } finally {
      // If we already navigated away, this won't run; otherwise, reset UI:
      submitBtn.disabled = false;
      submitBtn.textContent = "Login";
    }
  });

  //Decode the JWT payload to detect the role ("ADMIN" or "USER").
  function getRoleFromJwt(jwt) {
    try {
      const payload = JSON.parse(atob(jwt.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")));
      const roles = payload.roles || payload.authorities || payload.role || [];
      if (Array.isArray(roles)) return roles.includes("ADMIN") ? "ADMIN" : "USER";
      if (typeof roles === "string") return roles.toUpperCase();
      return "USER";
    } catch {
      return "USER";
    }
  }
});
