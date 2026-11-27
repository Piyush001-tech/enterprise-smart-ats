const API = "http://localhost:8080/api";

const container = document.getElementById("interviewsContainer");

function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;",
        '"': "&quot;", "'": "&#39;"
    })[c]);
}

async function getJSON(path) {
    const response = await fetch(API + path);
    if (!response.ok) {
        throw new Error("Request failed: " + response.status);
    }
    return response.json();
}

function displayDate(value) {
    if (!value) return "Date not provided";
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return escapeHTML(value);
    return date.toLocaleString([], {
        day: "numeric",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit"
    });
}

function safeMeetingURL(value) {
    if (!value) return "";
    try {
        const url = new URL(value);
        return ["http:", "https:"].includes(url.protocol) ? url.href : "";
    } catch {
        return "";
    }
}

async function loadCandidateInterviews() {
    const candidateId = sessionStorage.getItem("candidateId");

    if (!candidateId) {
        container.innerHTML =
            '<h3>Login required</h3><p>Please log in using your candidate account.</p>';
        return;
    }

    try {
        const [applications, interviews, jobs] = await Promise.all([
            getJSON(`/applications/candidate/${encodeURIComponent(candidateId)}`),
            getJSON("/interviews"),
            getJSON("/jobs")
        ]);

        const applicationMap = new Map(
            applications.map(a => [Number(a.id), a])
        );
        const jobMap = new Map(
            jobs.map(j => [Number(j.id), j.title])
        );

        const myInterviews = interviews
            .filter(i => applicationMap.has(Number(i.applicationId)))
            .sort((a, b) =>
                new Date(a.interviewDate || 0) - new Date(b.interviewDate || 0)
            );

        if (!myInterviews.length) {
            container.innerHTML = `
                <h3>No interviews scheduled yet</h3>
                <p>When a recruiter schedules an interview for one of your applications,
                the details will appear here.</p>
                <p><a class="orange" href="applications.html">View my applications →</a></p>`;
            return;
        }

        container.className = "";
        container.innerHTML = myInterviews.map(interview => {
            const application = applicationMap.get(Number(interview.applicationId));
            const jobTitle = jobMap.get(Number(application.jobId)) ||
                `Job #${application.jobId}`;
            const meetingURL = safeMeetingURL(interview.meetingLink);

            return `
                <article class="interview-card">
                    <div class="card-top">
                        <div>
                            <h2>${escapeHTML(jobTitle)}</h2>
                            <div class="meta">
                                Application #${escapeHTML(application.id)}<br>
                                Interview #${escapeHTML(interview.id)}
                            </div>
                        </div>
                        <span class="status">${escapeHTML(interview.status || "SCHEDULED")}</span>
                    </div>
                    <div class="details">
                        <div><strong>Interview date:</strong> ${escapeHTML(displayDate(interview.interviewDate))}</div>
                        <div><strong>Type:</strong> ${escapeHTML(interview.interviewType || "Not specified")}</div>
                        <div><strong>Interviewer:</strong> ${escapeHTML(interview.interviewerName || "Not specified")}</div>
                        ${interview.feedback ? `<div><strong>Feedback:</strong> ${escapeHTML(interview.feedback)}</div>` : ""}
                        ${meetingURL ? `<a class="meeting" href="${escapeHTML(meetingURL)}" target="_blank" rel="noopener noreferrer">Join interview →</a>` : ""}
                    </div>
                </article>`;
        }).join("");

    } catch (error) {
        console.error("Candidate interview loading error:", error);
        container.className = "message";
        container.textContent = "Unable to load interviews: " + error.message;
    }
}

document.getElementById("logoutLink").addEventListener("click", event => {
    event.preventDefault();
    sessionStorage.clear();
    window.location.href = "../index.html";
});

loadCandidateInterviews();
