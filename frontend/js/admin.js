const API = "http://localhost:8080/api";
const role = (sessionStorage.getItem("userRole") || "").toUpperCase();

if (role !== "ADMIN") {
    alert("Please log in with an administrator account.");
    window.location.href = "login.html";
}

let allUsers = [];
let activeRole = "ALL";

async function request(path) {
    const response = await fetch(API + path);
    if (!response.ok) throw new Error("Request failed: " + path + " (" + response.status + ")");
    return response.json();
}

function setMessage(message, error = false) {
    const element = document.getElementById("message");
    element.textContent = message;
    element.className = error ? "message error" : "message";
}

function safe(value) {
    return String(value ?? "—").replace(/[&<>"']/g, char => ({
        "&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;"
    }[char]));
}

function renderUsers() {
    const search = document.getElementById("userSearch").value.toLowerCase();
    const rows = allUsers.filter(user =>
        (activeRole === "ALL" || user.role === activeRole) &&
        (`${user.fullName} ${user.email}`.toLowerCase().includes(search))
    );

    document.getElementById("usersTable").innerHTML = rows.length
        ? rows.map(user => `<tr>
            <td>#${safe(user.id)}</td>
            <td>${safe(user.fullName)}</td>
            <td>${safe(user.email)}</td>
            <td><span class="role">${safe(user.role)}</span></td>
          </tr>`).join("")
        : '<tr><td colspan="4">No matching users found.</td></tr>';
}

async function loadDashboard() {
    setMessage("Loading dashboard data...");
    try {
        const [overview, users, jobs, applications] = await Promise.all([
            request("/admin/overview"),
            request("/admin/users"),
            request("/jobs"),
            request("/applications")
        ]);

        ["totalUsers","totalCandidates","totalRecruiters","totalJobs","totalApplications","totalInterviews"]
            .forEach(key => document.getElementById(key).textContent = overview[key] ?? 0);

        allUsers = users;
        renderUsers();

        document.getElementById("jobsTable").innerHTML = jobs.length
            ? jobs.slice().reverse().map(job => `<tr>
                <td>#${safe(job.id)}</td>
                <td>${safe(job.title)}</td>
                <td>${safe(job.location)}</td>
                <td>${safe(job.employmentType)}</td>
                <td><span class="role">${job.active === false ? "INACTIVE" : "ACTIVE"}</span></td>
              </tr>`).join("")
            : '<tr><td colspan="5">No jobs available.</td></tr>';

        document.getElementById("applicationsTable").innerHTML = applications.length
            ? applications.slice().reverse().map(app => `<tr>
                <td>#${safe(app.id)}</td>
                <td>${safe(app.candidateId)}</td>
                <td>${safe(app.jobId)}</td>
                <td>${safe(app.matchScore)}%</td>
                <td><span class="role">${safe(app.status)}</span></td>
              </tr>`).join("")
            : '<tr><td colspan="5">No applications available.</td></tr>';

        setMessage("Dashboard updated successfully.");
    } catch (error) {
        console.error(error);
        setMessage("Could not load all dashboard data. Check that the backend is running and the database is connected. " + error.message, true);
    }
}

document.getElementById("refreshBtn").addEventListener("click", loadDashboard);
document.getElementById("userSearch").addEventListener("input", renderUsers);

document.querySelectorAll(".filter").forEach(button => {
    button.addEventListener("click", () => {
        document.querySelectorAll(".filter").forEach(item => item.classList.remove("active"));
        button.classList.add("active");
        activeRole = button.dataset.role;
        renderUsers();
    });
});

document.getElementById("logoutBtn").addEventListener("click", () => {
    sessionStorage.clear();
    window.location.href = "login.html";
});

document.querySelectorAll(".nav").forEach(link => {
    link.addEventListener("click", () => {
        document.querySelectorAll(".nav").forEach(item => item.classList.remove("active"));
        link.classList.add("active");
    });
});

loadDashboard();
