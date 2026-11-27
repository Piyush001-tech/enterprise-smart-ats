const API_BASE_URL = "http://localhost:8080/api";

let allApplications = [];
let jobMap = new Map();

async function fetchJSON(url) {
    const response = await fetch(url);
    if (!response.ok) {
        throw new Error(`Request failed (${response.status})`);
    }
    return response.json();
}

function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[character]);
}

function formatDate(value) {
    if (!value) return "Date unavailable";
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return "Date unavailable";
    return date.toLocaleDateString(undefined, {
        day: "numeric",
        month: "short",
        year: "numeric"
    });
}

function renderApplications() {
    const container = document.getElementById("applicationsContainer");
    const search = document.getElementById("searchApplications").value.trim().toLowerCase();
    const status = document.getElementById("statusFilter").value;

    const filtered = allApplications.filter(application => {
        const jobTitle = jobMap.get(Number(application.jobId)) || `Job #${application.jobId}`;
        const matchesSearch = jobTitle.toLowerCase().includes(search);
        const matchesStatus = status === "all" ||
            String(application.status || "").toUpperCase() === status;
        return matchesSearch && matchesStatus;
    });

    document.getElementById("applicationCount").textContent =
        `${filtered.length} of ${allApplications.length} applications`;

    if (filtered.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <h3>No applications found</h3>
                <p>Try changing your search or status filter.</p>
                <a href="jobs.html">Explore available jobs →</a>
            </div>`;
        return;
    }

    container.innerHTML = filtered.map(application => {
        const jobTitle = jobMap.get(Number(application.jobId)) ||
            `Job #${application.jobId}`;
        const score = Number(application.matchScore);
        const safeScore = Number.isFinite(score) ? `${score}%` : "—";
        const applicationStatus = String(application.status || "UNKNOWN").toUpperCase();

        return `
            <article class="application-card">
                <div>
                    <h3>${escapeHTML(jobTitle)}</h3>
                    <div class="application-meta">
                        <span>Application ID: <strong>#${escapeHTML(application.id)}</strong></span>
                        <span>Applied: <strong>${escapeHTML(formatDate(application.appliedAt))}</strong></span>
                    </div>
                </div>
                <div class="application-right">
                    <div class="match-score">
                        <strong>${escapeHTML(safeScore)}</strong>
                        <small>AI MATCH</small>
                    </div>
                    <span class="status">${escapeHTML(applicationStatus)}</span>
                </div>
            </article>`;
    }).join("");
}

async function loadApplications() {
    const candidateId = sessionStorage.getItem("candidateId");
    const container = document.getElementById("applicationsContainer");

    if (!candidateId) {
        container.innerHTML = `
            <div class="error-state">
                <h3>Login required</h3>
                <p>Please log in with your candidate account to view your applications.</p>
            </div>`;
        document.getElementById("applicationCount").textContent = "";
        return;
    }

    try {
        const [applications, jobs] = await Promise.all([
            fetchJSON(`${API_BASE_URL}/applications/candidate/${candidateId}`),
            fetchJSON(`${API_BASE_URL}/jobs`)
        ]);

        allApplications = applications;
        jobMap = new Map(jobs.map(job => [Number(job.id), job.title]));

        allApplications.sort((a, b) =>
            new Date(b.appliedAt || 0) - new Date(a.appliedAt || 0)
        );

        renderApplications();
    } catch (error) {
        console.error("Applications loading error:", error);
        container.innerHTML = `
            <div class="error-state">
                <h3>Unable to load applications</h3>
                <p>${escapeHTML(error.message)}. Check that the backend is running.</p>
            </div>`;
        document.getElementById("applicationCount").textContent = "";
    }
}

document.getElementById("searchApplications")
    .addEventListener("input", renderApplications);

document.getElementById("statusFilter")
    .addEventListener("change", renderApplications);

loadApplications();
