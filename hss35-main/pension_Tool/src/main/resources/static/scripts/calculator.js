// calculator.js
// Handles UI reading, contribution calculations, chart rendering, and AI text polishing.

// UK auto-enrolment config
const UK = {
  QE_LOWER: 6240,     // £6,240
  QE_UPPER: 50270,    // £50,270
  MIN_EMPLOYEE: 5,    // 5% employee (workplace)
  MIN_EMPLOYER: 3     // 3% employer (workplace)
};

// ---------------------- Helpers ----------------------
function byId(id) { return document.getElementById(id); }
function getToken() { return localStorage.getItem("token") || localStorage.getItem("jwtToken") || ""; }
function formatGBP(n) { return new Intl.NumberFormat("en-GB", { style: "currency", currency: "GBP" }).format(n); }
function escapeHtml(t) {
  return (t || "").replace(/[&<>"']/g, s => ({ '&':'&amp;', '<':'&lt;', '>':'&gt;', '"':'&quot;', "'":'&#39;' }[s]));
}
function extractNumbers(str) {
  const m = (str.match(/-?\d+(?:,\d{3})*(?:\.\d+)?/g) || []).map(x => x.replace(/,/g, ''));
  return new Set(m);
}
function aiNumbersAreSafe(aiText, seedText) {
  const allowed = extractNumbers(seedText);
  const got = extractNumbers(aiText);
  for (const n of got) if (!allowed.has(n)) return false;
  return true;
}

// Parse “money-like” tokens robustly (e.g., "£40,000", "40000", "40k")
function parseMoneyToken(token, hasK = false) {
  if (!token) return NaN;
  let raw = token.replace(/£|\s|,/g, "");
  let v = parseFloat(raw);
  if (isNaN(v)) return NaN;
  if (hasK) v *= 1000;
  return v;
}

// ---------------------- Salary read from UI ----------------------
function readAnnualSalary() {
  const annualEl = byId("annualAmount");
  const monthlyEl = byId("monthlyAmount");
  let annual = NaN;

  if (annualEl && annualEl.value) {
    annual = parseFloat(annualEl.value);
  } else if (monthlyEl && monthlyEl.value) {
    const monthly = parseFloat(monthlyEl.value);
    annual = isNaN(monthly) ? NaN : monthly * 12;
  }
  return annual;
}

// ---------------------- Load persisted defaults ----------------------
window.onload = function () {
  const startDate = localStorage.getItem("startDate");
  const retirementDate = localStorage.getItem("retirementDate");
  const pensionType = localStorage.getItem("pensionType");

  if (startDate) byId("startDate").value = startDate;
  if (retirementDate) byId("retirementDate").value = retirementDate;

  if (pensionType) {
    const dropdown = byId("pensionType");
    for (let i = 0; i < dropdown.options.length; i++) {
      if (dropdown.options[i].value.trim().toLowerCase() === pensionType.trim().toLowerCase()) {
        dropdown.selectedIndex = i;
        break;
      }
    }
  }
  handlePensionTypeChange();
};

// ---------------------- UI helpers ----------------------
function handlePensionTypeChange() {
  const selectedType = byId("pensionType").value;
  const percentInput = byId("contributionPercent");
  const wrapper = byId("percentageWrapper");

  if (selectedType === "Workplace Pension") {
    if (wrapper) wrapper.style.display = "none";
    if (percentInput) percentInput.value = UK.MIN_EMPLOYEE;
  } else {
    if (wrapper) wrapper.style.display = "block";
    if (percentInput) percentInput.value = ""; // user sets this for Personal
  }
}

function toggleChart() {
  const container = byId("chartContainer");
  const btn = byId("chartToggleBtn");
  if (!container || !btn) return;

  if (container.style.display === "none") {
    container.style.display = "block";
    btn.textContent = "Hide Graph";
    container.scrollIntoView({ behavior: "smooth" });
  } else {
    container.style.display = "none";
    btn.textContent = "Show Graph";
  }
}

// ---------------------- Core pension maths ----------------------
function computeUK(type, annualSalary, userPersonalPct) {
  let baseAnnual, baseUsed, employeePct, employerPct;

  if (type === "Workplace Pension") {
    const band = Math.max(0, Math.min(annualSalary, UK.QE_UPPER) - UK.QE_LOWER);
    baseAnnual = band;
    baseUsed = "qualifying-earnings";
    employeePct = UK.MIN_EMPLOYEE;
    employerPct = UK.MIN_EMPLOYER;
  } else {
    baseAnnual = annualSalary;
    baseUsed = "all-earnings";
    employeePct = Number(userPersonalPct) || 0;
    employerPct = 0;
  }

  const baseMonthly = baseAnnual / 12;
  const employeeMonthly = baseMonthly * (employeePct / 100);
  const employerMonthly = baseMonthly * (employerPct / 100);

  return {
    baseAnnual,
    baseUsed,
    employeePct,
    employerPct,
    employeeMonthly,
    employerMonthly,
    totalMonthly: employeeMonthly + employerMonthly
  };
}

// ---------------------- Main calculate button ----------------------
function calculatePensions() {
  const start = new Date(byId("startDate").value);
  const end = new Date(byId("retirementDate").value);
  const annualSalary = readAnnualSalary();
  const type = byId("pensionType").value;

  const months = (end.getFullYear() - start.getFullYear()) * 12 + (end.getMonth() - start.getMonth());

  if (
    isNaN(annualSalary) || annualSalary <= 0 ||
    isNaN(start) || isNaN(end) || start >= end
  ) {
    alert("Please enter valid dates and a positive annual salary.");
    return;
  }

  const personalPct = parseFloat((byId("contributionPercent")?.value || "0").trim());
  if (type !== "Workplace Pension") {
    if (isNaN(personalPct) || personalPct <= 0 || personalPct > 100) {
      alert("Please enter a valid contribution percentage (1–100%)");
      return;
    }
  }

  const primary = computeUK(type, annualSalary, personalPct);
  const employeePerMonth = primary.employeeMonthly;
  const employerPerMonth = primary.employerMonthly;
  const totalEmployee = employeePerMonth * months;

  const altType = type === "Workplace Pension" ? "Personal Pension" : "Workplace Pension";
  const alt = computeUK(altType, annualSalary, personalPct);
  const altEmployeePerMonth = alt.employeeMonthly;
  const altTotalEmployee = altEmployeePerMonth * months;

  const baseText = (used) =>
    used === "qualifying-earnings"
      ? `Qualifying earnings band (£${UK.QE_LOWER.toLocaleString()}–£${UK.QE_UPPER.toLocaleString()})`
      : `All earnings`;

  byId("mainResult").innerHTML = `
    <strong>${escapeHtml(type)}</strong><br>
    Annual Salary: <strong>${formatGBP(annualSalary)}</strong><br>
    Contribution Basis: <strong>${baseText(primary.baseUsed)}</strong><br>
    Employee Rate: <strong>${primary.employeePct}%</strong>${primary.employerPct ? ` &nbsp;|&nbsp; Employer Rate: <strong>${primary.employerPct}%</strong>` : ""}<br>
    Employee Monthly: <strong>${formatGBP(employeePerMonth)}</strong>${employerPerMonth ? ` &nbsp;|&nbsp; Employer Monthly: <strong>${formatGBP(employerPerMonth)}</strong>` : ""}<br>
    Duration: <strong>${months} months</strong><br>
    <br><strong>Total Employee Deduction: ${formatGBP(totalEmployee)}</strong>
  `;

  byId("altResult").innerHTML = `
    <strong>${escapeHtml(altType)} (Alternative Scenario)</strong><br>
    Annual Salary: <strong>${formatGBP(annualSalary)}</strong><br>
    Contribution Basis: <strong>${baseText(alt.baseUsed)}</strong><br>
    Employee Rate: <strong>${alt.employeePct}%</strong>${alt.employerPct ? ` &nbsp;|&nbsp; Employer Rate: <strong>${alt.employerPct}%</strong>` : ""}<br>
    Employee Monthly: <strong>${formatGBP(altEmployeePerMonth)}</strong>${alt.employerPct ? ` &nbsp;|&nbsp; Employer Monthly: <strong>${formatGBP(alt.employerMonthly)}</strong>` : ""}<br>
    Duration: <strong>${months} months</strong><br>
    <br><strong>Total Employee Deduction: ${formatGBP(altTotalEmployee)}</strong>
  `;

  localStorage.setItem("startDate", byId("startDate").value);
  localStorage.setItem("retirementDate", byId("retirementDate").value);
  localStorage.setItem("pensionType", type);

  const ctx = byId("comparisonChart").getContext("2d");
  if (window.myChart) window.myChart.destroy();
  window.myChart = new Chart(ctx, {
    type: "bar",
    data: {
      labels: [type, altType],
      datasets: [{
        label: "Estimated Total Employee Deduction (£)",
        data: [totalEmployee, altTotalEmployee],
        backgroundColor: ["#007bff", "#28a745"]
      }]
    },
    options: {
      responsive: true,
      animation: { duration: 0 },
      plugins: {
        legend: { display: false },
        title: { display: true, text: "Employee Contributions Comparison" },
        tooltip: { callbacks: { label: (ctx) => '£' + Number(ctx.parsed.y).toLocaleString() } }
      },
      scales: {
        y: { beginAtZero: true, ticks: { callback: (v) => '£' + Number(v).toLocaleString() } }
      }
    }
  });
}

// ---------------------- Deterministic explanation (seed) ----------------------
function buildPlainExplanation({ annualSalary, personalPct, months, type, altType }) {
  const p = computeUK(type, annualSalary, personalPct);
  const a = computeUK(altType, annualSalary, personalPct);

  const basis = (u) =>
    u === "qualifying-earnings"
      ? `qualifying earnings only (between £${UK.QE_LOWER.toLocaleString()} and £${UK.QE_UPPER.toLocaleString()} per year)`
      : `all earnings`;

  const lines = [
    `You chose: ${type}`,
    ``,
    `Inputs`,
    `• Annual salary: ${formatGBP(annualSalary)}`,
    `• Contribution basis: ${basis(p.baseUsed)}`,
    `• Employee rate: ${p.employeePct}%${p.employerPct ? `; Employer rate: ${p.employerPct}%` : ""}`,
    `• Duration: ${months} months`,
    ``,
    `Formulas`,
    `1) Contribution base (per month) = (${p.baseUsed === 'all-earnings' ? 'annual salary' : 'qualifying band'}) ÷ 12`,
    `2) Employee monthly = Base × (Employee % ÷ 100)`,
    p.employerPct ? `3) Employer monthly = Base × (Employer % ÷ 100)` : ``,
    ``,
    `Result`,
    `• Employee monthly: ${formatGBP(p.employeeMonthly)}${p.employerPct ? `; Employer monthly: ${formatGBP(p.employerMonthly)}` : ""}`,
    `• Total employee over ${months} months: ${formatGBP(p.employeeMonthly * months)}`
  ].filter(Boolean);

  // Alternative scenario
  lines.push(
    ``,
    `Alternative Scenario: ${altType}`,
    `• Basis: ${basis(a.baseUsed)}`,
    `• Rates: Employee ${a.employeePct}%${a.employerPct ? `, Employer ${a.employerPct}%` : ""}`,
    `• Employee monthly: ${formatGBP(a.employeeMonthly)}${a.employerPct ? `; Employer monthly: ${formatGBP(a.employerMonthly)}` : ""}`,
    `• Total employee over ${months} months: ${formatGBP(a.employeeMonthly * months)}`
  );

  return lines.join("\n");
}

function readInputsForExplain() {
  const start = new Date(byId("startDate").value);
  const end = new Date(byId("retirementDate").value);
  const annualSalary = readAnnualSalary();
  const type = byId("pensionType").value;
  const months = (end.getFullYear() - start.getFullYear()) * 12 + (end.getMonth() - start.getMonth());
  const personalPct = parseFloat((byId("contributionPercent")?.value || "0").trim());
  const altType = type === "Workplace Pension" ? "Personal Pension" : "Workplace Pension";
  return { start, end, annualSalary, type, months, personalPct, altType };
}

// ---------------------- AI polish prompt ----------------------
function makeAiPromptFromInputs(s) {
  const p = computeUK(s.type, s.annualSalary, s.personalPct);
  const a = computeUK(s.altType, s.annualSalary, s.personalPct);

  const payload = {
    inputs: {
      pensionType: s.type,
      annualSalary: s.annualSalary,
      months: s.months,
      personalPct: s.personalPct
    },
    primary: {
      baseUsed: p.baseUsed,
      employeePct: p.employeePct,
      employerPct: p.employerPct,
      employeeMonthly: p.employeeMonthly,
      employerMonthly: p.employerMonthly,
      totalEmployee: p.employeeMonthly * s.months
    },
    alternative: {
      type: s.altType,
      baseUsed: a.baseUsed,
      employeePct: a.employeePct,
      employerPct: a.employerPct,
      employeeMonthly: a.employeeMonthly,
      employerMonthly: a.employerMonthly,
      totalEmployee: a.employeeMonthly * s.months
    },
    constants: {
      QE_LOWER: UK.QE_LOWER,
      QE_UPPER: UK.QE_UPPER,
      RULES: "Workplace uses qualifying earnings only: min(annualSalary, QE_UPPER) - QE_LOWER; Personal uses all earnings."
    }
  };

  return [
    "You are rewriting a calculation without changing any numbers.",
    "IMPORTANT RULES:",
    "• Do NOT recalculate or introduce any new figures.",
    "• Use ONLY the numbers provided inside <DATA>…</DATA>.",
    "• Keep amounts in GBP (£) and percentages the same.",
    "• If something is unclear, omit it rather than guessing.",
    "",
    "<DATA>",
    JSON.stringify(payload),
    "</DATA>",
    "",
    "TASK:",
    "Rewrite the explanation for a non-technical UK user in friendly plain English.",
    "Include:",
    "• Which earnings base is used (qualifying vs all),",
    "• Employee monthly, employer monthly (if any),",
    "• Duration in months,",
    "• Total employee contribution over the period.",
    "Again: DO NOT add, remove, or change any numbers."
  ].join("\n");
}

async function askAiToPolish(textSeed, s) {
  const token = getToken();
  if (!token) return textSeed;

  try {
    const strictPrompt = makeAiPromptFromInputs(s) +
      "\n\nHere is the base text to rewrite (numbers are authoritative):\n<BASE>\n" +
      textSeed + "\n</BASE>";
    const res = await fetch("/api/chat/ask", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Authorization": `Bearer ${token}`
      },
      body: JSON.stringify({ message: strictPrompt })
    });

    const text = await res.text();

    if (!res.ok || !aiNumbersAreSafe(text, textSeed)) {
      const reason = !res.ok ? `${res.status} ${res.statusText}` : "Introduced numbers not in the calculation";
      return textSeed + `\n\n(Note: AI explanation kept deterministic — ${reason}.)`;
    }
    return text || textSeed;
  } catch {
    return textSeed + `\n\n(Note: AI explanation unavailable — network error)`;
  }
}

// ---------------------- Explain button ----------------------
document.addEventListener("DOMContentLoaded", function () {
  const explainBtn = byId("explainBtn");
  if (!explainBtn) return;

  explainBtn.addEventListener("click", async function () {
    const s = readInputsForExplain();

    const invalidDates = isNaN(s.annualSalary) || s.annualSalary <= 0 || isNaN(s.start) || isNaN(s.end) || s.start >= s.end;
    const needsPct = s.type === "Personal Pension";
    const invalidPct = needsPct && (isNaN(s.personalPct) || s.personalPct <= 0 || s.personalPct > 100);

    if (invalidDates || invalidPct) {
      byId("explainText").textContent =
        "Please enter valid dates, annual salary, and (for Personal Pension) a contribution percentage before requesting an explanation.";
    } else {
      const plain = buildPlainExplanation({
        annualSalary: s.annualSalary, personalPct: s.personalPct, months: s.months, type: s.type, altType: s.altType
      });
      byId("explainText").textContent = "Preparing explanation…";

      const polished = await askAiToPolish(plain, s);
      byId("explainText").textContent = polished;

      const area = byId("calcChatArea");
      if (area && !area.hasChildNodes()) {
        chatAddMessage("ai", "Hi! Ask anything about this calculation — e.g. “What if I contribute 8%?”");
      }
    }

    const modalEl = byId("explainModal");
    if (modalEl && typeof bootstrap !== "undefined") {
      const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
      modal.show();
    }
  });
});

// ---------------------- Inline chat UI ----------------------
function chatAddMessage(role, text) {
  const area = byId("calcChatArea");
  if (!area) return;
  const wrap = document.createElement("div");
  wrap.style.margin = "8px 0";
  wrap.innerHTML =
    role === "user"
      ? `<div style="display:flex;gap:8px;"><div style="font-weight:600;">You:</div><div>${escapeHtml(text)}</div></div>`
      : `<div style="display:flex;gap:8px;"><div style="font-weight:600;color:#0d6efd;">AI:</div><div>${escapeHtml(text)}</div></div>`;
  area.appendChild(wrap);
  area.scrollTop = area.scrollHeight;
}

function buildCalcContextForAI() {
  const s = readInputsForExplain();
  const base = buildPlainExplanation({
    annualSalary: s.annualSalary, personalPct: s.personalPct, months: s.months, type: s.type, altType: s.altType
  });

  return [
    "You are assisting inside a pension calculator.",
    "Use GBP (£) and round to whole pounds in examples.",
    "Be concise and concrete.",
    "",
    "Current calculation summary:",
    base
  ].join("\n");
}

// ---------------------- Intent router (robust) ----------------------
function classifyIntent(q) {
  const t = q.trim().toLowerCase();

  // Switch type
  if (/\bswitch (to )?(personal|workplace)\b/.test(t) || /\b(use|change to)\s+(personal|workplace)\b/.test(t)) {
    const toPersonal = /\bpersonal\b/.test(t);
    return { kind: "switchType", to: toPersonal ? "Personal Pension" : "Workplace Pension" };
  }

  // Percent: if "employer" present -> employerPct else employeePct
  const pct = t.match(/(\d+(?:\.\d+)?)\s*%/);
  if (pct) {
    const val = parseFloat(pct[1]);
    if (/employer/.test(t)) return { kind: "employerPct", value: val };
    return { kind: "employeePct", value: val };
  }

  // Salary with £
  const pound = t.match(/£\s*([\d][\d,]*(?:\.\d+)?)(\s*k\b)?/);
  if (pound) {
    return { kind: "salary", value: parseMoneyToken(pound[1], Boolean(pound[2])) };
  }

  // Salary phrase … number (e.g., "annual salary is 30000", "salary 40k")
  const salPhrase = t.match(/\b(annual\s+)?(salary|pay|income)\b[^0-9£k]*([£]?\s*[\d][\d,]*(?:\.\d+)?)(\s*k\b)?/);
  if (salPhrase) {
    const val = parseMoneyToken(salPhrase[3], Boolean(salPhrase[4]));
    if (!isNaN(val)) return { kind: "salary", value: val };
  }

  // Bare number + k with salary word elsewhere
  const bareK = t.match(/(\d+(?:\.\d+)?)\s*k\b/);
  if (bareK && /\b(annual\s+)?(salary|pay|income)\b/.test(t)) {
    return { kind: "salary", value: parseFloat(bareK[1]) * 1000 };
  }

  // Duration changes
  const yrs = t.match(/(\d+)\s*(years?|yrs?)\b/);
  const mos = t.match(/(\d+)\s*(months?|mos?)\b/);
  if (yrs) return { kind: "durationYears", value: parseInt(yrs[1], 10) };
  if (mos) return { kind: "durationMonths", value: parseInt(mos[1], 10) };

  // Explanation
  if (/\b(explain|why|how (was|is)|breakdown|derive|calculated)\b/.test(t)) {
    return { kind: "explain" };
  }

  return { kind: "general" };
}

// ---------------------- Scenario override & recompute (FIXED) ----------------------
function buildScenarioWithOverrides(baseState, overrides = {}) {
  const next = { ...baseState };

  if (overrides.type) next.type = overrides.type;
  if (typeof overrides.annualSalary === "number" && !isNaN(overrides.annualSalary)) next.annualSalary = overrides.annualSalary;
  if (typeof overrides.personalPct === "number" && !isNaN(overrides.personalPct)) next.personalPct = overrides.personalPct;

  if (typeof overrides.months === "number") {
    const d = new Date(next.start);
    d.setMonth(d.getMonth() + overrides.months);
    next.end = d;
    next.months = overrides.months;
  }
  if (typeof overrides.years === "number") {
    const d = new Date(next.start);
    d.setFullYear(d.getFullYear() + overrides.years);
    next.end = d;
    next.months = overrides.years * 12;
  }

  // helper to keep % sensible
  const clampPct = (v, fallback) => (Number.isFinite(v) && v > 0 && v <= 100) ? v : fallback;

  // Allow overriding both employee and employer % in workplace what-ifs
  const employeeOverride = (typeof overrides.personalPct === "number") ? clampPct(overrides.personalPct, null) : null;
  const employerOverride = (typeof overrides.employerPct === "number") ? clampPct(overrides.employerPct, null) : null;

  function computeWithOverride(type, annual, userPct) {
    let baseAnnual, baseUsed, employeePct, employerPct;
    if (type === "Workplace Pension") {
      const band = Math.max(0, Math.min(annual, UK.QE_UPPER) - UK.QE_LOWER);
      baseAnnual = band; baseUsed = "qualifying-earnings";
      // FIX: respect overrides (previously always 5% for employee)
      employeePct = (employeeOverride !== null) ? employeeOverride : UK.MIN_EMPLOYEE;
      employerPct  = (employerOverride !== null) ? employerOverride  : UK.MIN_EMPLOYER;
    } else {
      baseAnnual = annual; baseUsed = "all-earnings";
      employeePct = clampPct(userPct, 0);
      employerPct = 0;
    }
    const baseMonthly = baseAnnual / 12;
    const employeeMonthly = baseMonthly * (employeePct / 100);
    const employerMonthly = baseMonthly * (employerPct / 100);
    return { baseAnnual, baseUsed, employeePct, employerPct, employeeMonthly, employerMonthly };
  }

  const pType = next.type;
  const p = computeWithOverride(pType, next.annualSalary, next.personalPct);
  const altType = pType === "Workplace Pension" ? "Personal Pension" : "Workplace Pension";
  const theAlt = computeWithOverride(altType, next.annualSalary, next.personalPct);
  const a = theAlt;

  const basis = (u) =>
    u === "qualifying-earnings"
      ? `qualifying earnings only (between £${UK.QE_LOWER.toLocaleString()} and £${UK.QE_UPPER.toLocaleString()} per year)`
      : `all earnings`;

  const lines = [
    `You chose: ${pType}`,
    ``,
    `Inputs`,
    `• Annual salary: ${formatGBP(next.annualSalary)}`,
    `• Contribution basis: ${basis(p.baseUsed)}`,
    `• Employee rate: ${p.employeePct}%${p.employerPct ? `; Employer rate: ${p.employerPct}%` : ""}`,
    `• Duration: ${next.months} months`,
    ``,
    `Result`,
    `• Employee monthly: ${formatGBP(p.employeeMonthly)}${p.employerPct ? `; Employer monthly: ${formatGBP(p.employerMonthly)}` : ""}`,
    `• Total employee over ${next.months} months: ${formatGBP(p.employeeMonthly * next.months)}`,
    ``,
    `Alternative Scenario: ${altType}`,
    `• Basis: ${basis(a.baseUsed)}`,
    `• Rates: Employee ${a.employeePct}%${a.employerPct ? `, Employer ${a.employerPct}%` : ""}`,
    `• Employee monthly: ${formatGBP(a.employeeMonthly)}${a.employerPct ? `; Employer monthly: ${formatGBP(a.employerMonthly)}` : ""}`,
    `• Total employee over ${next.months} months: ${formatGBP(a.employeeMonthly * next.months)}`
  ];

  return { next, seedText: lines.join("\n") };
}

// ---------------------- Chat send (intent → recompute → polish) ----------------------
async function sendCalcChat() {
  const btn = byId("calcChatSend");
  const prompt = byId("calcChatPrompt");
  const status = byId("calcChatStatus");
  const token = getToken();

  const message = (prompt?.value || "").trim();
  if (!message) return;

  const s = readInputsForExplain();
  const invalidDates = isNaN(s.annualSalary) || s.annualSalary <= 0 || isNaN(s.start) || isNaN(s.end) || s.start >= s.end;
  const needsPct = s.type === "Personal Pension";
  const invalidPct = needsPct && (isNaN(s.personalPct) || s.personalPct <= 0 || s.personalPct > 100);

  if (invalidDates || invalidPct) {
    chatAddMessage("ai", "Please enter valid dates, annual salary and (for Personal Pension) contribution % first.");
    return;
  }

  chatAddMessage("user", message);
  prompt.value = "";
  if (btn) btn.disabled = true;
  if (status) status.textContent = "Thinking…";

  const intent = classifyIntent(message);

  let seedText;

  if (intent.kind === "employeePct") {
    ({ seedText } = buildScenarioWithOverrides(s, { personalPct: intent.value }));
  } else if (intent.kind === "employerPct") {
    ({ seedText } = buildScenarioWithOverrides(s, { employerPct: intent.value }));
  } else if (intent.kind === "salary") {
    ({ seedText } = buildScenarioWithOverrides(s, { annualSalary: intent.value }));
  } else if (intent.kind === "durationYears") {
    ({ seedText } = buildScenarioWithOverrides(s, { years: intent.value }));
  } else if (intent.kind === "durationMonths") {
    ({ seedText } = buildScenarioWithOverrides(s, { months: intent.value }));
  } else if (intent.kind === "switchType") {
    ({ seedText } = buildScenarioWithOverrides(s, { type: intent.to }));
  } else if (intent.kind === "explain") {
    seedText = buildPlainExplanation({
      annualSalary: s.annualSalary, personalPct: s.personalPct, months: s.months, type: s.type, altType: s.altType
    });
  } else {
    seedText = buildCalcContextForAI(); // general Q&A guardrail
  }

  try {
    const res = await fetch("/api/chat/ask", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(token ? { "Authorization": `Bearer ${token}` } : {})
      },
      body: JSON.stringify({
        message:
`You are assisting in a pension calculator.

Task: Answer the user's question. If the request implied a "what-if", the numbers below already reflect the new scenario.
Use only the numbers inside <DATA> and do not invent new ones. Keep GBP (£) formatting.

<DATA>
${seedText}
</DATA>

Now respond clearly in 4–8 concise bullet points, then a one-line takeaway.`
      })
    });

    const text = await res.text();

    if (res.status === 401 || res.status === 403) {
      chatAddMessage("ai", "Your session is invalid/expired. Please log in again.");
    } else if (!res.ok) {
      chatAddMessage("ai", `Couldn’t process that (${res.status}). ${text || ""}`);
    } else {
      if (!aiNumbersAreSafe(text, seedText)) {
        chatAddMessage("ai", "Here’s the safe calculation summary:\n\n" + seedText);
      } else {
        chatAddMessage("ai", text || "No response.");
      }
    }
  } catch {
    chatAddMessage("ai", "Network error. Please try again.");
  } finally {
    if (btn) btn.disabled = false;
    if (status) status.textContent = "";
  }
}

// ---------------------- Wire chat controls ----------------------
document.addEventListener("DOMContentLoaded", () => {
  const sendBtn = byId("calcChatSend");
  const box = byId("calcChatPrompt");
  if (sendBtn) sendBtn.addEventListener("click", sendCalcChat);
  if (box) {
    box.addEventListener("keydown", (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key === "Enter") {
        e.preventDefault();
        sendCalcChat();
      }
    });
  }
});
