// profile.js - handles profile page data fetching, displaying user info,
// checking contribution status, and allowing contribution requests. 

//Get the saved JWT token from localStorage.
document.addEventListener("DOMContentLoaded", function () {
  const token = localStorage.getItem("token");

  //If no token exists, block access and redirect to login.
  if (!token) {
    alert("Unauthorized access. Please login.");
    window.location.href = "login.html";
    return;
  }

//Call backend /api/auth/profile with Bearer token to get user details.
  fetch("/api/auth/profile", {
    method: "GET",
    headers: {
      Authorization: "Bearer " + token
    }
  })
    .then(response => {
      if (!response.ok) throw new Error("Unauthorized");
      return response.json();
    })

  //If the logged-in account is admin, redirect to admin dashboard.
    .then(data => {
      if (data.email === "admin@pensiontool.com") {
        window.location.href = "admin-dashboard.html";
        return;
      }

  //Fill in profile page elements with user details.
      document.getElementById("userName").textContent = data.fullName || "User";
      document.getElementById("userNameDetails").textContent = data.fullName || "-";
      document.getElementById("userEmail").textContent = data.email || "-";
      document.getElementById("userStart").textContent = data.workStartDate || "-";
      document.getElementById("userRetire").textContent = data.retirementDate || "-";
      document.getElementById("userScheme").textContent = data.pensionSchemeType || "-";
      document.getElementById("userSalary").textContent = data.salary ? `£${parseFloat(data.salary).toFixed(2)}` : "-";
      document.getElementById("userSchemeTypeDisplay").textContent = data.pensionSchemeType || "-";
  
  //Store key fields locally for future use (e.g., pension-calculator).
      localStorage.setItem("startDate", data.workStartDate);
      localStorage.setItem("retirementDate", data.retirementDate);
      localStorage.setItem("pensionType", data.pensionSchemeType);

  //Show personal contribution input only if scheme is "Personal Pension".
      if (data.pensionSchemeType === "Personal Pension") {
        document.getElementById("personalContribution").style.display = "block";
      } else {
        document.getElementById("personalContribution").style.display = "none";
      }

  //Fetch the user’s contribution request status. 
      fetch("/api/auth/user/contribution-status", {
        headers: { Authorization: "Bearer " + token }
      })
        .then(res => {
          if (!res.ok) throw new Error("No request");
          return res.json();
        })
        .then(req => {
          const statusBox = document.getElementById("contributionStatus");
          if (req.status === "Approved") {
            statusBox.textContent = `✅ Approved`;
            statusBox.style.color = "green";
          } else if (req.status === "Rejected") {
            statusBox.textContent = `❌ Rejected`;
            statusBox.style.color = "red";
          } else {
            statusBox.textContent = `⏳ Pending`;
            statusBox.style.color = "#ffa500";
          }
        })
        .catch(() => {
          const statusBox = document.getElementById("contributionStatus");
          statusBox.textContent = "⏳ No request yet.";
          statusBox.style.color = "#666";
        });
    })

  //If profile fetch fails (token invalid/expired), clear token and force re-login.
    .catch(error => {
      console.error("Profile fetch failed:", error);
      alert("Unauthorized access. Please login.");
      localStorage.removeItem("token");
      window.location.href = "login.html";
    });
});

//Contribution request
//Allows user to send a contribution request for approval.
function requestContribution() {
  const token = localStorage.getItem("token");
  const schemeType = document.getElementById("userSchemeTypeDisplay").textContent;

//Base payload includes scheme type.
  let payload = { schemeType: schemeType };

//For personal pensions, validate and include contribution percentage.
  if (schemeType === "Personal Pension") {
    const rate = parseFloat(document.getElementById("contributionAmount").value);
    if (isNaN(rate) || rate <= 0 || rate > 100) {
      alert("Please enter a valid percentage between 1 and 100.");
      return;
    }
    payload.amount = rate.toFixed(2);
  }

  fetch("/api/auth/user/request-contribution", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: "Bearer " + token
    },
    body: JSON.stringify(payload)
  })
    .then(res => {
      if (!res.ok) throw new Error("Request failed.");
      return res.text();
    })
    .then(msg => {
      alert(msg);
      const statusBox = document.getElementById("contributionStatus");
      statusBox.textContent = `⏳ Pending`;
      statusBox.style.color = "#ffa500";
    })
    .catch(err => {
      console.error("Error:", err);
      alert("Something went wrong.");
    });
}
