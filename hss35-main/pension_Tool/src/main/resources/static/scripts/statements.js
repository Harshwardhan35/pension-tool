// statements.js handles fetching, displaying, filtering, and downloading pension statements for authenticated users.

// ---------- Auth guard ----------
const token = localStorage.getItem("token"); // Get JWT token from local storage
if (!token) {
  alert("Unauthorized access. Please login.");
  window.location.href = "login.html";
}

// ---------- Show only these message types ----------
const ALLOWED_PATTERNS = [
  /pension\s+deducted\s+by\s+admin/i,
  /employer\s+contribution/i
];

// ---------- State ----------
let statementsData = [];   // filtered & de-duplicated statements from API
let currentView = [];      // last-filtered rows currently shown

// ---------- Boot ----------
document.addEventListener("DOMContentLoaded", init);

async function init() {
  await loadStatements();
  wireFilters();
  applyFilters(); // initial render with no filters
}

// ---------- Fetch ----------
async function loadStatements() {
  try {
    const response = await fetch("/api/statements", {
      headers: { Authorization: "Bearer " + token }
    });
    if (!response.ok) throw new Error("Failed to fetch statements");

    const raw = await response.json();

    // Normalize, keep only admin-deduction & employer-match
    const normalized = (raw || [])
      .map(s => ({
        timestamp: s.timestamp || s.date || s.createdAt,
        message: (s.message || "").trim(),
        amount: typeof s.amount === "number" ? s.amount : Number(s.amount || 0)
      }))
      .filter(s => !!s.timestamp && ALLOWED_PATTERNS.some(rx => rx.test(s.message)));

    // De-duplicate: key by (dateOnly + normalizedMessage + amount)
    const seen = new Set();
    const deduped = [];
    for (const s of normalized) {
      const dateKey = formatDate(s.timestamp); // dd/mm/yyyy
      const msgKey = s.message.toLowerCase().replace(/\s+/g, " ").trim();
      const amtKey = Number(s.amount || 0).toFixed(2);
      const key = `${dateKey}|${msgKey}|${amtKey}`;
      if (!seen.has(key)) {
        seen.add(key);
        deduped.push(s);
      }
    }

    // Sort newest first
    statementsData = deduped.sort((a, b) => new Date(b.timestamp) - new Date(a.timestamp));
  } catch (err) {
    console.error(err);
    alert("Error loading pension statements.");
  }
}

// ---------- Filters UI ----------
function wireFilters() {
  const searchInput = document.getElementById("searchInput");
  const applyBtn    = document.getElementById("applyFiltersBtn");
  const fromInput   = document.getElementById("fromDate");
  const toInput     = document.getElementById("toDate");

  if (searchInput) searchInput.addEventListener("input", applyFilters); // live search
  if (applyBtn)    applyBtn.addEventListener("click", applyFilters);
  if (fromInput)   fromInput.addEventListener("keydown", e => e.key === "Enter" && applyFilters());
  if (toInput)     toInput.addEventListener("keydown",   e => e.key === "Enter" && applyFilters());
}

// ---------- Apply filters (search + date range) ----------
function applyFilters() {
  const q = (document.getElementById("searchInput")?.value || "").trim().toLowerCase();
  const from = parseDateOnly(document.getElementById("fromDate")?.value);
  const to   = endOfDay(parseDateOnly(document.getElementById("toDate")?.value));

  const filtered = statementsData.filter(s => {
    const d = new Date(s.timestamp);
    if (isNaN(d)) return false;

    const dateStr = d.toLocaleDateString("en-GB");
    const matchesQuery =
      !q ||
      s.message.toLowerCase().includes(q) ||
      String(s.amount).includes(q) ||
      dateStr.includes(q);

    const inFrom = !from || d >= from;
    const inTo   = !to   || d <= to;

    return matchesQuery && inFrom && inTo;
  });

  renderTable(filtered);
}

// ---------- Render ----------
function renderTable(rows) {
  const tableBody = document.querySelector("#statementTable tbody");
  const emptyMsg  = document.getElementById("emptyMessage");
  tableBody.innerHTML = "";
  currentView = rows || [];

  if (!rows || rows.length === 0) {
    if (emptyMsg) emptyMsg.style.display = "block";
    return;
  } else {
    if (emptyMsg) emptyMsg.style.display = "none";
  }

  rows.forEach(s => {
    const tr = document.createElement("tr");
    const dateStr = formatDate(s.timestamp);
    const amt = Number(s.amount || 0);
    const amtClass = amt < 0 ? "text-danger" : "text-success";

    tr.innerHTML = `
      <td>${dateStr}</td>
      <td>${escapeHtml(s.message)}</td>
      <td class="${amtClass}">£${amt.toFixed(2)}</td>
    `;
    tableBody.appendChild(tr);
  });
}

// ---------- PDF (exports filtered view) ----------
function downloadPDF() {
  const { jsPDF } = window.jspdf;
  const doc = new jsPDF();

  const source = (currentView && currentView.length) ? currentView : statementsData;

  // Title
  doc.setFontSize(16);
  doc.text("Pension Statement Report (Admin deductions & Employer matches)", 14, 20);

  // Rows
  const tableRows = source.map(s => [
    formatDate(s.timestamp),
    s.message,
    `£${Number(s.amount || 0).toFixed(2)}`
  ]);

  doc.autoTable({
    startY: 30,
    head: [["Date", "Message", "Amount (£)"]],
    body: tableRows,
    styles: { fontSize: 10 }
  });

  doc.save("pension_statements.pdf");
}

// ---------- Helpers ----------
function parseDateOnly(value) {
  if (!value) return null;
  const d = new Date(value + "T00:00:00");
  return isNaN(d) ? null : d;
}
function endOfDay(d) {
  if (!d) return null;
  const e = new Date(d);
  e.setHours(23, 59, 59, 999);
  return e;
}
function formatDate(ts) {
  const d = new Date(ts);
  return isNaN(d) ? "-" : d.toLocaleDateString("en-GB");
}
function escapeHtml(str) {
  return (str || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

// Expose for inline onclick in HTML
window.downloadPDF = downloadPDF;
