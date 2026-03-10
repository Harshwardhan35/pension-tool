// register.js — handles registration UI logic, validation, and API calls.
//This script controls the register form, validates inputs, and sends user data to backend.

//Helpers
// Utility function to grab an element by ID.
function byId(id) { return document.getElementById(id); }
function show(el, yes) { if (el) el.style.display = yes ? "block" : "none"; } //Show or hide an element by toggling its display.

//Elements
//Cache references to pension type dropdown and related input groups.
const pensionTypeEl  = byId("pensionType");
const rateGroup      = byId("pensionRateGroup");   // personal pension rate wrapper
const rateInput      = byId("personalPensionRate");
const employerGroup  = byId("employerGroup");      // workplace employer wrapper
const employerSelect = byId("employerId");

//Load employers
//Fetch employer list from backend and populate the dropdown.
async function loadEmployers() {
  try {
    const res = await fetch("/api/public/employers");
    if (!res.ok) throw new Error("Failed to load employers");
    const list = await res.json();

    employerSelect.innerHTML = '<option value="">Select Employer</option>';
    list.forEach(e => {
      const opt = document.createElement("option");
      opt.value = e.id;
      opt.textContent = `${e.name} (${e.employerRatePercent}%)`;
      employerSelect.appendChild(opt);
    });
  } catch (err) {
    employerSelect.innerHTML = '<option value="">Error loading employers</option>';
    alert(err.message);
  }
}

//Toggle fields
//Show/hide personal rate or employer section based on pension type selected.
function handlePensionTypeChange() {
  const type = pensionTypeEl?.value || "";
  const isPersonal = type === "Personal Pension";
  const isWork     = type === "Workplace Pension";

  show(rateGroup, isPersonal);
  show(employerGroup, isWork);

  //Load employer list dynamically only when workplace option is chosen.
  if (isWork && employerSelect && employerSelect.options.length <= 1) {
    loadEmployers();
  }
}

//Attach event to pensionType select, also call on page load to initialize UI.
if (pensionTypeEl) {
  pensionTypeEl.addEventListener("change", handlePensionTypeChange);
  document.addEventListener("DOMContentLoaded", handlePensionTypeChange);
}

//Submit
//Main function triggered on form submit; validates and sends data to backend.
async function handleRegister(event) {
  event.preventDefault(); // Prevent page reload

  // Emails
  const email = byId("email").value.trim();
  const confirmEmail = byId("confirmEmail")?.value.trim();

  // Email format
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  if (!emailRegex.test(email) || !email.endsWith(".com")) {
    alert("Please enter a valid email address ending with .com");
    return;
  }
  // Email match
  if (confirmEmail && email !== confirmEmail) {
    alert("Email and Confirm Email do not match.");
    return;
  }

  // Passwords
  const password = byId("password").value;
  const confirmPassword = byId("confirmPassword")?.value;

  const passwordRegex = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?#&])[A-Za-z\d@$!%*?#&]{8,}$/;
  if (!passwordRegex.test(password)) {
    alert("Password must be at least 8 characters long and include uppercase, lowercase, number, and symbol.");
    return;
  }
  if (confirmPassword && password !== confirmPassword) {
    alert("Password and Confirm Password do not match.");
    return;
  }

  // Salary
  const salaryRaw = byId("salary").value;
  const salary = parseFloat(salaryRaw);
  if (isNaN(salary) || salary <= 0) {
    alert("Please enter a valid positive salary.");
    return;
  }

  // Pension selection
  const pensionType = pensionTypeEl.value;
  let personalRate = null;
  let employerId = null;

  //If personal pension, validate contribution rate (1–100%).
  if (pensionType === "Personal Pension") {
    const rateRaw = rateInput?.value;
    const rateNum = rateRaw ? parseFloat(rateRaw) : NaN;
    if (!rateRaw || isNaN(rateNum) || rateNum <= 0 || rateNum > 100) {
      alert("Please enter a valid Personal Pension contribution (1–100%).");
      return;
    }
  //If workplace pension, ensure an employer is selected.
    personalRate = rateNum;
  } else if (pensionType === "Workplace Pension") {
    employerId = employerSelect?.value || "";
    if (!employerId) {
      alert("Please select your employer for Workplace Pension.");
      return;
    }
  } else {
    alert("Please select a valid Pension Scheme Type.");
    return;
  }

  // Payload
  //Prepare user registration data in JSON format for backend.
  const data = {
    fullName: byId("fullName").value,
    email: email,
    workStartDate: byId("startDate").value,
    retirementDate: byId("retirementDate").value,
    pensionSchemeType: pensionType,
    password: password,
    salary: salary,
    personalPensionRate: personalRate,
    employerId: employerId
  };

  try {
    //Send POST request to backend API with registration data.
    const response = await fetch("/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data)
    });

    // Handle both JSON & plain text responses
    //Try parsing backend response as JSON first, fallback to plain text.
    let resultText = "";
    try {
      const json = await response.clone().json();
      resultText = json.message || JSON.stringify(json);
    } catch {
      resultText = await response.text();
    }

   //If server returned error status, show failure message.
    if (!response.ok) {
      alert("Registration failed: " + (resultText || "Unknown error"));
      return;
    }
   //On success, alert user and redirect to login page.
    alert(resultText || "Registration successful! Please verify your email.");
    window.location.href = "login.html";
  } catch (error) {
    alert("Error: " + error.message);
  }
}

// Expose globally for onsubmit="handleRegister(event)"
// Attach handler to window so HTML form can call it directly.
window.handleRegister = handleRegister;
