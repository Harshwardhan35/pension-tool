document.addEventListener("DOMContentLoaded", function () {
  const token = localStorage.getItem("token");

  //Check if token exists
  if (!token) {
    alert("Unauthorized access. Please login.");
    window.location.href = "/login.html";
    return;
  }

  //Fetch salary history from backend
  fetch("http://localhost:8080/api/user/salary-history", {
    method: "GET",
    headers: {
      "Authorization": `Bearer ${token}`
    }
  })
    .then(response => {
      if (!response.ok) {
        if (response.status === 401 || response.status === 403) {
          alert("Session expired or unauthorized. Please login again.");
          localStorage.removeItem("token");
          window.location.href = "/login.html";
        }
        throw new Error(`HTTP error! Status: ${response.status}`);
      }
      return response.json();
    })
    .then(data => {
      //Fill user profile info
      document.getElementById("userName").textContent = data.fullName || "-";
      document.getElementById("pensionType").textContent = data.pensionSchemeType || "-";
      document.getElementById("currentSalary").textContent = data.currentSalary?.toFixed(2) || "0.00";

      //Render salary history
      const tbody = document.getElementById("salaryTable");
      tbody.innerHTML = "";

      if (data.salaryHistory && data.salaryHistory.length > 0) {
        data.salaryHistory.forEach(entry => {
          const tr = document.createElement("tr");
          tr.innerHTML = `
            <td>£${entry.amount.toFixed(2)}</td>
            <td>${new Date(entry.updatedAt).toLocaleString()}</td>
          `;
          tbody.appendChild(tr);
        });
      } else {
        tbody.innerHTML = "<tr><td colspan='2'>No salary history found.</td></tr>";
      }
    })
    .catch(error => {
      console.error("Fetch error:", error);
      alert("Error fetching salary data. See console for details.");
    });
});
