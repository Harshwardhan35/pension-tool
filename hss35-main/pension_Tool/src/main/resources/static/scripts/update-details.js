// update-details.js
// Securely loads user data and handles profile updates with dynamic pension inputs (personal rate / employer).

document.addEventListener("DOMContentLoaded", async function () {
  const token = localStorage.getItem("token");
  if (!token) {
    alert("Unauthorized access. Please login.");
    window.location.href = "login.html";
    return;
  }

  // --- DOM refs
  const fullNameEl = document.getElementById("fullName");
  const emailEl = document.getElementById("email");
  const startDateEl = document.getElementById("startDate");
  const retirementDateEl = document.getElementById("retirementDate");
  const pensionTypeEl = document.getElementById("pensionType");
  const salaryEl = document.getElementById("salary");

  const rateGroup = document.getElementById("pensionRateGroup");
  const personalRateEl = document.getElementById("personalPensionRate");

  // NEW: employer UI
  const employerGroup = document.getElementById("employerGroup");   // add <div id="employerGroup"> in HTML
  const employerSelect = document.getElementById("employerId");     // add <select id="employerId"> in HTML

  // --- helpers
  function toggleSections() {
    const isPersonal = pensionTypeEl.value === "Personal Pension";
    const isWork = pensionTypeEl.value === "Workplace Pension";
    if (rateGroup) rateGroup.style.display = isPersonal ? "block" : "none";
    if (employerGroup) employerGroup.style.display = isWork ? "block" : "none";
    if (isWork && employerSelect && employerSelect.options.length <= 1) {
      loadEmployers(); // lazy load once
    }
  }

  async function loadEmployers() {
    try {
      const res = await fetch("/api/public/employers");
      if (!res.ok) throw new Error("HTTP " + res.status);
      const employers = await res.json();
      employerSelect.innerHTML =
        '<option value="">Select employer</option>' +
        employers
          .map(e => `<option value="${e.id}">${e.name} (${e.employerRatePercent}% match)</option>`)
          .join("");
    } catch (e) {
      alert("Failed to load employers.");
    }
  }

  // --- fetch profile
  try {
    const res = await fetch("/api/auth/profile", {
      headers: { Authorization: "Bearer " + token }
    });
    if (!res.ok) throw new Error("Failed to fetch profile");

    const data = await res.json();

    // Populate inputs
    fullNameEl.value = data.fullName || "";
    emailEl.value = data.email || "";
    startDateEl.value = data.workStartDate || "";
    retirementDateEl.value = data.retirementDate || "";
    pensionTypeEl.value = data.pensionSchemeType || "";
    salaryEl.value = (data.salary ?? "") === "" ? "" : data.salary;

    // Personal pension
    if (data.pensionSchemeType === "Personal Pension") {
      rateGroup.style.display = "block";
      personalRateEl.value = data.personalPensionRate ?? "";
    }

    // Workplace pension (preselect employer if present)
    if (data.pensionSchemeType === "Workplace Pension") {
      if (employerGroup) employerGroup.style.display = "block";
      await loadEmployers();
      const existingEmployerId =
        data.employerId ||
        (Array.isArray(data.employers) && data.employers.length ? data.employers[0].id : null);
      if (existingEmployerId) employerSelect.value = existingEmployerId;
    }
  } catch (err) {
    console.error("Error loading profile:", err);
    alert("Error loading profile. Please try again.");
    window.location.href = "login.html";
    return;
  }

  // Toggle fields when type changes
  pensionTypeEl.addEventListener("change", toggleSections);
  toggleSections(); // ensure correct state on load

  // --- submit update
  document.getElementById("updateForm").addEventListener("submit", async function (e) {
    e.preventDefault();

    const pensionType = pensionTypeEl.value;

    // Collect personal rate only for Personal Pension
    let personalRate = null;
    if (pensionType === "Personal Pension") {
      const val = personalRateEl.value;
      if (!val || isNaN(val) || Number(val) <= 0) {
        alert("Please enter a valid Personal Pension contribution % (> 0).");
        return;
      }
      personalRate = Number(val);
    }

    // Collect employer only for Workplace Pension
    let employerId = null;
    if (pensionType === "Workplace Pension") {
      employerId = employerSelect ? employerSelect.value || null : null;
      if (!employerId) {
        alert("Please select your employer for Workplace Pension.");
        return;
      }
    }

    // Salary validation
    const salaryNum = Number(salaryEl.value);
    if (isNaN(salaryNum) || salaryNum < 0) {
      alert("Please enter a valid Salary amount (≥ 0).");
      return;
    }

    // Payload (keeps your original fields; NEW: employerId when applicable)
    const payload = {
      fullName: fullNameEl.value,
      workStartDate: startDateEl.value,
      retirementDate: retirementDateEl.value,
      email: emailEl.value,
      pensionSchemeType: pensionType,
      salary: salaryNum,
      personalPensionRate: personalRate,
      employerId: employerId
    };

    try {
      const res = await fetch("/api/auth/update", {
        method: "PUT",
        headers: {
          "Content-Type": "application/json",
          Authorization: "Bearer " + token
        },
        body: JSON.stringify(payload)
      });

      const message = await res.text();
      if (res.ok) {
        alert("✅ " + (message || "Profile updated successfully."));
        window.location.href = "profile.html";
      } else {
        alert("❌ " + message);
      }
    } catch (err) {
      alert("Update failed: " + err.message);
    }
  });
});
