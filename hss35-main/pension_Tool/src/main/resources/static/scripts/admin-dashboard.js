// admin-dashboard.js — manages user list, approvals, and deductions with KPI updates.

/* ---------------------- Auth ---------------------- */
function getToken() {
  // Support both keys (different parts of your app save token differently)
  return localStorage.getItem("token") || localStorage.getItem("jwtToken");
}
const token = getToken();
if (!token) {
  alert("Unauthorized access. Please login.");
  window.location.href = "login.html";
}

/* ---------------------- State ---------------------- */
const approvedUsers = new Set();     // users approved this session
const alreadyDeducted = new Set();   // prevent double deduction after approve
const usersByEmail  = {};            // quick lookup for salary/scheme by email

// Helper to set text safely
const setTxt = (id, val) => { const el = document.getElementById(id); if (el) el.textContent = val; };
const money  = (n) => "£" + Number(n || 0).toFixed(2);

/* ---------------------- Boot ---------------------- */
// Load users first, then requests (so employer previews can use salaries)
window.addEventListener("DOMContentLoaded", async () => {
  // Initialize KPI placeholders to zeros (avoids lingering "—")
  setTxt("totalUsers", "0");
  setTxt("pendingRequests", "0");
  setTxt("monthlyOutflow", money(0));
  setTxt("approvedThisMonth", "0");

  await fetchUsers();
  await fetchRequests();
});

/* ---------------------- Helpers ---------------------- */
async function getEmployerRate(email) {
  try {
    const res = await fetch(`/api/admin/employer-rate/${encodeURIComponent(email)}`, {
      headers: { Authorization: "Bearer " + token }
    });
    if (!res.ok) return 0;
    const rate = await res.json();
    const n = Number(rate);
    return Number.isFinite(n) ? n : 0;
  } catch {
    return 0;
  }
}

/* ---------------------- Users ------------------------ */
async function fetchUsers() {
  try {
    const res = await fetch("/api/admin/users", {
      headers: { Authorization: "Bearer " + token }
    });
    if (!res.ok) throw new Error("Failed to fetch users");
    const users = await res.json();

    // cache for quick lookup
    users.forEach(u => (usersByEmail[u.email] = u));

    populateUserTable(users);

    // KPI: total registered (exclude admin row)
    setTxt("totalUsers", String(users.filter(u => u.email !== "admin@pensiontool.com").length));
  } catch (error) {
    alert("Failed to load users: " + error.message);
  }
}

function populateUserTable(users) {
  const tbody = document.querySelector("#userTable tbody");
  if (!tbody) return;
  tbody.innerHTML = "";

  users.forEach(user => {
    if (user.email === "admin@pensiontool.com") return; // Skip admin row

    const row = document.createElement("tr");
    row.innerHTML = `
      <td>${user.fullName || "-"}</td>
      <td>${user.email}</td>
      <td>${user.workStartDate || "-"}</td>
      <td>${user.retirementDate || "-"}</td>
      <td>${money(user.salary)}</td>
      <td>${user.pensionSchemeType || "-"}</td>
      <td>
        <button class="btn btn-sm btn-warning btn-cut"
                onclick="cutPension(this, '${user.email}', ${Number(user.salary) || 0}, '${user.pensionSchemeType || ""}')">
          Deduct
        </button>
      </td>
    `;
    tbody.appendChild(row);
  });
}

/* ------------------- Deduct -------------------- */
async function cutPension(btn, email, annualSalary, schemeType) {
  if (!approvedUsers.has(email)) {
    alert("❌ This user’s contribution request has not been approved yet.\nPlease approve or reject it first.");
    return;
  }
  if (alreadyDeducted.has(email)) {
    alert("⚠ Pension has already been deducted once for this approved request.");
    return;
  }

  try {
    btn.disabled = true;

    // Fetch latest approved request for this user (to get contribution %)
    const res = await fetch(`/api/admin/contribution-request/${encodeURIComponent(email)}`, {
      headers: { Authorization: "Bearer " + token }
    });
    if (!res.ok) throw new Error("Could not fetch user request.");
    const request = await res.json();

    let requestedPercent = parseFloat(request.amount);
    // Legacy default: Workplace Pension => 5% if missing
    if (isNaN(requestedPercent) || requestedPercent <= 0) {
      if (schemeType === "Workplace Pension") requestedPercent = 5.0;
      else { alert("Invalid contribution percentage."); return; }
    }

    // Employee deduction
    const monthlySalary   = Number(annualSalary) / 12;
    const deductionAmount = +(monthlySalary * requestedPercent / 100).toFixed(2);

    // Employer preview
    let employerPreview = "";
    if (schemeType === "Workplace Pension") {
      const employerPercent = await getEmployerRate(email);
      if (employerPercent > 0) {
        const employerAmount = +(monthlySalary * employerPercent / 100).toFixed(2);
        employerPreview = `\nEmployer contribution (≈${employerPercent}%): ${money(employerAmount)} will be added as a separate entry.`;
      }
    }

    const ok = confirm(
      `✅ Approve pension deduction of ${money(deductionAmount)}\n` +
      `(${requestedPercent}% of monthly salary: ${money(monthlySalary)})?` +
      employerPreview + `\n\nClick OK to continue.`
    );
    if (!ok) return;

    // Deduct (backend may also add employer match)
    const deductRes = await fetch(`/api/admin/deduct/${encodeURIComponent(email)}?amount=${deductionAmount}`, {
      method: "PUT",
      headers: { Authorization: "Bearer " + token }
    });
    const msg = await deductRes.text();
    if (!deductRes.ok) { alert("❌ " + msg); return; }

    alert("✅ " + msg);
    alreadyDeducted.add(email);

    // KPI: increase monthly outflow
    const currentOutflow = Number(String(document.getElementById("monthlyOutflow")?.textContent || "0").replace(/[£,]/g, "")) || 0;
    setTxt("monthlyOutflow", money(currentOutflow + deductionAmount));

    // Refresh user table
    fetchUsers();
  } catch (err) {
    alert("❌ Error deducting pension: " + err.message);
  } finally {
    btn.disabled = false;
  }
}

/* ----------------- Requests table -------------------- */
async function fetchRequests() {
  try {
    const res = await fetch("/api/admin/contribution-requests", {
      headers: { Authorization: "Bearer " + token }
    });
    if (!res.ok) throw new Error("Failed to fetch requests");
    const list = await res.json();
    populateRequestTable(list);

    // KPI: pending count
    setTxt("pendingRequests", String((list || []).length));
  } catch (err) {
    alert("Failed to load contribution requests.");
    console.error("Error fetching requests:", err);
  }
}

function populateRequestTable(requests) {
  const tbody = document.querySelector("#requestTable tbody");
  if (!tbody) return;
  tbody.innerHTML = "";

  requests.forEach(req => {
    const row = document.createElement("tr");
    row.setAttribute("data-request-id", req.id);

    row.innerHTML = `
      <td>${req.userEmail}</td>
      <td>${req.schemeType}</td>
      <td>${req.amount ? req.amount + "%" : "-"}</td>
      <td class="employer-preview">—</td>
      <td>${req.createdAt ? req.createdAt.substring(0, 10) : "-"}</td>
      <td class="status-cell">${req.status}</td>
      <td>
        <button class="btn btn-success btn-sm me-2" onclick="approveRequest('${req.id}', '${req.userEmail}', this)">Approve</button>
        <button class="btn btn-danger btn-sm" onclick="rejectRequest('${req.id}', this)">Reject</button>
      </td>
    `;
    tbody.appendChild(row);

    // Fill employer preview (async)
    (async () => {
      const user = usersByEmail[req.userEmail];
      const cell = row.querySelector(".employer-preview");
      if (!cell) return;

      if (!user || user.pensionSchemeType !== "Workplace Pension") {
        cell.textContent = "—";
        return;
      }
      const monthlySalary   = Number(user.salary || 0) / 12;
      const employerPercent = await getEmployerRate(req.userEmail);
      cell.textContent = employerPercent > 0 ? money((monthlySalary * employerPercent / 100).toFixed(2)) : "—";
    })();
  });
}

/* ---------------- Approve / Reject ------------------- */
async function approveRequest(id, email, btn) {
  if (!confirm("Approve this contribution request?")) return;

  try {
    btn.disabled = true;

    // 1) Approve on server
    const res = await fetch("/api/admin/contribution-approve", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer " + token
      },
      body: JSON.stringify({ id })
    });

    // If server returns an error, show it
    if (!res.ok) {
      const serverMsg = await res.text();
      alert("Approval failed: " + serverMsg);
      return;
    }

    // 2) Mark as approved locally & remove row
    approvedUsers.add(email);
    const row = btn.closest("tr");
    if (row && row.parentElement) row.parentElement.removeChild(row);

    // 3) Build a *consistent* message using the SAME logic as cutPension()
    const user = usersByEmail[email] || {};
    const monthlySalary = Number(user.salary || 0) / 12;

    // Read the latest request to get the explicit percent if present
    let requestedPercent = NaN;
    try {
      const reqRes = await fetch(`/api/admin/contribution-request/${encodeURIComponent(email)}`, {
        headers: { Authorization: "Bearer " + token }
      });
      if (reqRes.ok) {
        const req = await reqRes.json();
        requestedPercent = parseFloat(req.amount);
      }
    } catch {
      /* ignore and fall back below */
    }

    // Use the SAME default used in cutPension() (5% for Workplace when missing)
    if (isNaN(requestedPercent) || requestedPercent <= 0) {
      if (user.pensionSchemeType === "Workplace Pension") {
        requestedPercent = 5.0;
      } else {
        requestedPercent = 0;
      }
    }

    const employeeAmount = +(monthlySalary * requestedPercent / 100).toFixed(2);

    // Employer side (if applicable), same as cutPension()
    let employerAmount = 0;
    if (user.pensionSchemeType === "Workplace Pension") {
      const employerPercent = await getEmployerRate(email);
      if (employerPercent > 0) {
        employerAmount = +(monthlySalary * employerPercent / 100).toFixed(2);
      }
    }

    // 4) Final friendly alert that matches the Deduct dialog math
    const parts = [`employee ${money(employeeAmount)}`];
    if (employerAmount > 0) parts.push(`employer ${money(employerAmount)}`);
    alert(`Request approved for ${email} (${parts.join(", ")})`);

    // KPI updates: pending -1, approvals +1 (safe if elements not present)
    setTxt(
      "pendingRequests",
      String(Math.max(0, (Number(document.getElementById("pendingRequests")?.textContent) || 0) - 1))
    );
    setTxt(
      "approvedThisMonth",
      String((Number(document.getElementById("approvedThisMonth")?.textContent) || 0) + 1)
    );
  } catch (err) {
    alert("Approval failed.");
    console.error(err);
  } finally {
    btn.disabled = false;
  }
}

async function rejectRequest(id, btn) {
  if (!confirm("Reject this contribution request?")) return;

  try {
    btn.disabled = true;
    const res = await fetch("/api/admin/contribution-reject", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer " + token
      },
      body: JSON.stringify({ id })
    });

    const msg = await res.text();
    if (!res.ok) { alert("Rejection failed: " + msg); return; }
    alert(msg);

    const row = btn.closest("tr");
    if (row && row.parentElement) row.parentElement.removeChild(row);

    // KPI: pending -1
    setTxt(
      "pendingRequests",
      String(Math.max(0, (Number(document.getElementById("pendingRequests")?.textContent) || 0) - 1))
    );
  } catch (err) {
    alert("Rejection failed.");
    console.error(err);
  } finally {
    btn.disabled = false;
  }
}


function logout() {
  localStorage.removeItem("token");
  localStorage.removeItem("jwtToken");
  window.location.href = "login.html";
}

function filterUsers() {
  const input = (document.getElementById("searchInput")?.value || "").toLowerCase();
  const rows  = document.querySelectorAll("#userTable tbody tr");
  rows.forEach(row => {
    const name  = (row.cells[0]?.textContent || "").toLowerCase();
    const email = (row.cells[1]?.textContent || "").toLowerCase();
    row.style.display = name.includes(input) || email.includes(input) ? "" : "none";
  });
}

function downloadPDF() {
  const { jsPDF } = window.jspdf || {};
  if (!jsPDF) { alert("PDF library not loaded."); return; }

  const doc = new jsPDF();
  doc.text("Registered Users", 14, 16);
  doc.autoTable({
    html: "#userTable",
    startY: 20,
    styles: { fontSize: 8, cellPadding: 2 },
    headStyles: { fillColor: [15, 61, 110], textColor: 255 }
  });
  doc.save("registered_users.pdf");
}

// Expose for inline handlers
window.logout = logout;
window.filterUsers = filterUsers;
window.downloadPDF = downloadPDF;
window.cutPension = cutPension;
window.approveRequest = approveRequest;
window.rejectRequest = rejectRequest;
