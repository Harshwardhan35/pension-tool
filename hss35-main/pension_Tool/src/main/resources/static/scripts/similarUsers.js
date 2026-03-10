//similarUsers.js - loads "similar users" list, applies client-side filters/sorting,
//and renders the results into a table with preview support.

//Get the JWT token stored after login.
document.addEventListener("DOMContentLoaded", function () {
  const token = localStorage.getItem("token");

//If no token, block page access and redirect to login.
  if (!token) {
    alert("Unauthorized access. Please login.");
    window.location.href = "login.html";
    return;
  }

  //DOM refs (cache important UI elements) 
  const kInput = byId("kInput");              // input field for "k" nearest users
  const sortBy = byId("sortBy");              // dropdown for sort criteria
  const spinner = byId("spinner");            // spinner element for loading
  const statusText = byId("statusText");      // text label next to spinner
  const tbody = byId("resultsBody");          // <tbody> where rows are inserted
  const emptyState = byId("emptyState");      // message when no results
  const resultCount = byId("resultCount");    // badge showing number of results

//Optional filters (checkboxes in HTML)
  const filterWorkplace = byId("filterWorkplace");        // filter: Workplace
  const filterPersonal = byId("filterPersonal");          // filter: Personal
  const filterNearRetirement = byId("filterNearRetirement"); // filter: Near retirement

//Events
  byId("logoutBtn")?.addEventListener("click", () => {
    localStorage.removeItem("token");
    window.location.href = "login.html";
  });

//When form is submitted, trigger user fetch.
  byId("controls").addEventListener("submit", function (e) {
    e.preventDefault();
    loadSimilarUsers();
  });

  // Auto-reload on filter/sort change 
  [sortBy, filterWorkplace, filterPersonal, filterNearRetirement].forEach(el => {
    el?.addEventListener("change", loadSimilarUsers);
  });

// Initial load
  loadSimilarUsers();

// Core loader
//Read the "k" value, clamp between 1–9999, default 5.
  async function loadSimilarUsers() {
    const k = clampInt(kInput?.value, 1, 9999, 5);

//Reset UI while loading.
    showBusy(true, " Loading…");
    setEmpty(false);
    tbody.innerHTML = "";
    setCount(0);

//This line makes a request to backend:
//similarUsers.js (frontend) = GET /api/user/similar
//SecurityConfig.java (permits authenticated /api/user/**)
//JwtAuthFilter.java (extract & validate JWT using JwtUtil.java)
//UserSimilarityController#getSimilarUsers()
//UserSimilarityService#findNearestUsers()
//UserRepository#findAll() + ContributionRequestRepository
//Returns List<User> as JSON 

    try {
      const res = await fetch(`/api/user/similar?k=${encodeURIComponent(k)}`, {
        method: "GET",
        headers: { Authorization: `Bearer ${token}` }
      });

      if (!res.ok) {
        const txt = await res.text();
        throw new Error(txt || "Failed to load similar users");
      }

      let users = await res.json();
      if (!Array.isArray(users)) users = [];

//remove admins from result
      users = users.filter(u => String(u.role || "").toUpperCase() !== "ADMIN");

//Client-side filters (optional, only if checkboxes exist)
      users = applyFilters(users);

//Sorting
//Sort client-side, default by salary.
      const key = sortBy?.value || "salary";
      users.sort((a, b) => {
        if (key === "salary") return num(a.salary) - num(b.salary);
        if (key === "savings") return num(a.projectedSavingsAtRetirement) - num(b.projectedSavingsAtRetirement);
        if (key === "contribution") return num(a.monthlyContribution) - num(b.monthlyContribution);
        return 0;
      });

      if (!users.length) {
        setEmpty(true);
        setCount(0);
        return;
      }

//Render rows
//Build <tr> rows with user data.
      const rows = users.map(renderRow).join("");
      tbody.innerHTML = rows;
      setCount(users.length);

      // Optional toast from upgraded HTML
      window.showToast?.("Loaded similar users");
    } catch (err) {
      console.error(err);
      alert(err?.message || "Error loading similar users");
    } finally {
      showBusy(false);
    }
  }

  //Helpers
  //Convert one user object into an HTML table row.
  function renderRow(u) {
    const name = safe(u.fullName || "-");
    const email = safe(u.email || "-");
    const salary = formatGBP0(u.salary);
    const contrib = formatGBP0(u.monthlyContribution);
    const savings = formatGBP0(u.projectedSavingsAtRetirement);
    const retire = safe(u.retirementDate || "-");
    const pType = getPensionType(u);

    // avatar initials
    const initials = getInitials(u.fullName);

    // payload for quick preview modal (consumed by [data-user-preview] listener in HTML)
    const preview = [
      `Name: ${name}`,
      `Email: ${email}`,
      `Pension: ${pType || "-"}`,
      `Salary: ${salary}`,
      `Monthly Contribution: ${contrib}`,
      `Total Savings: ${savings}`,
      `Retirement Date: ${retire}`
    ].join(" | ");

    return `
      <tr>
        <td>
          <span class="avatar">${initials}</span>
          ${name}
        </td>
        <td>${email}</td>
        <td class="text-end">${salary}</td>
        <td class="text-end">${contrib}</td>
        <td class="text-end">${savings}</td>
        <td>${retire}</td>
        <td class="text-center">
          <button type="button" class="btn btn-outline-primary btn-sm" data-user-preview="${escapeAttr(preview)}">
            Preview
          </button>
        </td>
      </tr>
    `;
  }

//Filter list by checkboxes (Workplace, Personal, Near Retirement).
  function applyFilters(list) {
    const wantWorkplace = !!filterWorkplace?.checked;
    const wantPersonal = !!filterPersonal?.checked;
    const nearRet = !!filterNearRetirement?.checked;

  //If no filter selected, return as is
    if (!wantWorkplace && !wantPersonal && !nearRet) return list;

    const today = new Date();

    return list.filter(u => {
      let ok = true;

      // Pension type filter
      if (wantWorkplace || wantPersonal) {
        const p = (getPensionType(u) || "").toLowerCase();
        const isWork = p.includes("workplace");
        const isPersonal = p.includes("personal");
        if (wantWorkplace && !isWork) ok = false;
        if (wantPersonal && !isPersonal) ok = false;
      }

      // Near retirement (< 5 years)
      if (ok && nearRet) {
        const rd = parseDate(u.retirementDate);
        if (!rd) ok = false;
        else {
          const diffYears = (rd - today) / (1000 * 60 * 60 * 24 * 365.25);
          if (diffYears >= 5 || diffYears < 0) ok = false;
        }
      }

      return ok;
    });
  }

  function getPensionType(u) {
    // Handle different possible property names from backend
    return u.pensionType || u.pensionSchemeType || "";
  }

  function setEmpty(show) {
    if (emptyState) emptyState.style.display = show ? "block" : "none";
  }

  function showBusy(isBusy, msg = "") {
    if (spinner) spinner.style.display = isBusy ? "inline-block" : "none";
    if (statusText) statusText.textContent = isBusy ? msg : "";
  }

  function setCount(n) {
    if (resultCount) resultCount.textContent = String(n);
  }

  function formatGBP0(n) {
    if (n === null || n === undefined || n === "") return "-";
    const numVal = Number(n);
    if (Number.isNaN(numVal)) return "-";
    // Keep headers showing £ while values are formatted with GBP symbol too
    return new Intl.NumberFormat("en-GB", { style: "currency", currency: "GBP", maximumFractionDigits: 0 }).format(numVal);
  }

  function num(v) {
    const x = Number(v);
    return Number.isFinite(x) ? x : 0;
  }

  function parseDate(d) {
    if (!d) return null;
    const dt = new Date(d);
    return isNaN(dt.getTime()) ? null : dt;
  }

  function clampInt(val, min, max, fallback) {
    const n = parseInt(val, 10);
    if (Number.isNaN(n)) return fallback;
    return Math.max(min, Math.min(max, n));
  }

  function getInitials(name) {
    if (!name) return "U";
    const parts = String(name).trim().split(/\s+/);
    const first = (parts[0] || "").charAt(0);
    const last = (parts[parts.length - 1] || "").charAt(0);
    return (first + last).toUpperCase();
  }

  function safe(str) {
    return String(str).replace(/[&<>"']/g, s => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#039;" }[s]));
  }

  // For attribute values (e.g., data-user-preview)
  function escapeAttr(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/"/g, "&quot;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
  }

  function byId(id) { return document.getElementById(id); }
});
