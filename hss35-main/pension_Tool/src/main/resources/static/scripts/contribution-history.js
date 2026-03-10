// contribution-history.js
// Show ONLY: (1) Pension deducted by admin (employee)  (2) Employer contribution (match)

const token = localStorage.getItem("token");
if (!token) {
  alert("Unauthorized access. Please login.");
  window.location.href = "login.html";
}

// ---- Config: which messages we keep ----
const ALLOWED_PATTERNS = [
  /pension\s+deducted\s+by\s+admin/i,
  /employer\s+contribution/i
];

// ---- State ----
let allStatements = [];   // normalized + filtered + de-duplicated
let currentView = [];     // last-rendered rows

document.addEventListener("DOMContentLoaded", init);

async function init() {
  await loadStatements();
  wireFilters();
  applyFilters(); // initial render
}

async function loadStatements() {
  const tbody = document.querySelector("#contributionTable tbody");
  try {
    const res = await fetch("/api/statements", {
      method: "GET",
      headers: { Authorization: "Bearer " + token }
    });
    if (!res.ok) throw new Error("Unauthorized or server error");

    const data = await res.json();

    // Normalize -> keep only allowed messages
    const normalized = (data || [])
      .map(s => ({
        timestamp: s.timestamp || s.date || s.createdAt,
        message: (s.message || "").trim(),
        amount: typeof s.amount === "number" ? s.amount : Number(s.amount || 0)
      }))
      .filter(s => !!s.timestamp && ALLOWED_PATTERNS.some(rx => rx.test(s.message)));

    // ---- De-duplicate: key by (dateOnly + normalizedMessage + amount) ----
    const seen = new Set();
    const deduped = [];
    for (const s of normalized) {
      const dateKey = formatDateOnly(s.timestamp); // dd/mm/yyyy
      const msgKey  = s.message.toLowerCase().replace(/\s+/g, " ").trim();
      const amtKey  = Number(s.amount || 0).toFixed(2);
      const key = `${dateKey}|${msgKey}|${amtKey}`;
      if (!seen.has(key)) {
        seen.add(key);
        deduped.push(s);
      }
    }

    // newest first
    allStatements = deduped.sort((a, b) => new Date(b.timestamp) - new Date(a.timestamp));

    if (allStatements.length === 0) {
      const row = tbody.insertRow();
      const cell = row.insertCell(0);
      cell.colSpan = 3;
      cell.textContent = "No contribution history found.";
      cell.style.textAlign = "center";
    }
  } catch (err) {
    console.error("Error loading contributions:", err);
    alert("Failed to load contribution history.");
  }
}

function wireFilters() {
  const search = document.getElementById("searchInput");
  const fromEl = document.getElementById("fromDate");
  const toEl   = document.getElementById("toDate");
  const apply  = document.getElementById("applyFiltersBtn");

  if (search) search.addEventListener("input", applyFilters);
  if (apply)  apply.addEventListener("click", applyFilters);
  if (fromEl) fromEl.addEventListener("keydown", e => e.key === "Enter" && applyFilters());
  if (toEl)   toEl.addEventListener("keydown",   e => e.key === "Enter" && applyFilters());
}

// Called by inline onkeyup too
function filterContributions() { applyFilters(); }

function applyFilters() {
  const q = (document.getElementById("searchInput")?.value || "").trim().toLowerCase();
  const from = parseDateOnly(document.getElementById("fromDate")?.value);
  const to   = endOfDay(parseDateOnly(document.getElementById("toDate")?.value));

  const filtered = allStatements.filter(s => {
    const d = new Date(s.timestamp);
    if (isNaN(d)) return false;

    const dateStr = d.toLocaleString("en-GB");
    const matchesQuery =
      !q ||
      s.message.toLowerCase().includes(q) ||
      String(s.amount).includes(q) ||
      dateStr.toLowerCase().includes(q);

    const inFrom = !from || d >= from;
    const inTo   = !to   || d <= to;

    return matchesQuery && inFrom && inTo;
  });

  renderTable(filtered);
}

function renderTable(rows) {
  const tbody   = document.querySelector("#contributionTable tbody");
  const totalEl = document.getElementById("totalContribution");

  tbody.innerHTML = "";
  currentView = rows || [];

  if (!rows || rows.length === 0) {
    const r = tbody.insertRow();
    const c = r.insertCell(0);
    c.colSpan = 3;
    c.textContent = "No contribution history found.";
    c.style.textAlign = "center";
    if (totalEl) totalEl.textContent = "Total: £0.00";
    return;
  }

  let total = 0;
  rows.forEach(s => {
    const tr = document.createElement("tr");
    const dateStr = new Date(s.timestamp).toLocaleString("en-GB");
    const amt = Number(s.amount || 0);
    const amtStr = "£" + amt.toFixed(2);

    // Color by message type: admin deduction -> red, employer match -> green
    const isEmployer = /employer\s+contribution/i.test(s.message);
    const amtClass = isEmployer ? "text-success" : "text-danger";

    tr.innerHTML = `
      <td>${dateStr}</td>
      <td>${escapeHtml(s.message)}</td>
      <td class="${amtClass}">${amtStr}</td>
    `;
    tbody.appendChild(tr);
    total += amt;
  });

  if (totalEl) totalEl.textContent = `Total: £${total.toFixed(2)}`;
}

function downloadToPDF() {
  const { jsPDF } = window.jspdf;
  const doc = new jsPDF();
  const source = (currentView && currentView.length) ? currentView : allStatements;
  const totalText = document.getElementById("totalContribution")?.innerText || "";

  doc.text("Contribution History (Admin deductions & Employer matches)", 14, 16);

  const tableRows = source.map(s => [
    new Date(s.timestamp).toLocaleString("en-GB"),
    s.message,
    "£" + Number(s.amount || 0).toFixed(2)
  ]);

  doc.autoTable({
    startY: 22,
    head: [["Date", "Message", "Amount (£)"]],
    body: tableRows,
    styles: { cellPadding: 3, fontSize: 10 },
    headStyles: { fillColor: [0, 51, 102], textColor: 255 }
  });

  const y = (doc.lastAutoTable && doc.lastAutoTable.finalY) ||
            (doc.previousAutoTable && doc.previousAutoTable.finalY) || 30;

  doc.text(totalText, 14, y + 10);
  doc.save("contribution_history.pdf");
}

// ---- Utils ----
function parseDateOnly(v) {
  if (!v) return null;
  const d = new Date(v + "T00:00:00");
  return isNaN(d) ? null : d;
}
function endOfDay(d) {
  if (!d) return null;
  const e = new Date(d);
  e.setHours(23, 59, 59, 999);
  return e;
}
function formatDateOnly(ts) {
  const d = new Date(ts);
  return isNaN(d) ? "-" : d.toLocaleDateString("en-GB");
}
function escapeHtml(str) {
  return (str || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

// expose for inline handlers
window.filterContributions = filterContributions;
window.downloadToPDF = downloadToPDF;
function logout() {
  localStorage.removeItem("token");
  window.location.href = "login.html";
}
window.logout = logout;
