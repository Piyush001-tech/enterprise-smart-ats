const API_BASE_URL = "http://localhost:8080/api";

const jobsContainer = document.getElementById("jobsContainer");

async function loadJobs() {
    try {
        const response = await fetch(`${API_BASE_URL}/jobs`);

        if (!response.ok) {
            throw new Error("Unable to load jobs");
        }

        const jobs = await response.json();

        if (jobs.length === 0) {
            jobsContainer.innerHTML = "<p>No jobs are currently available.</p>";
            return;
        }

        jobsContainer.innerHTML = jobs.map(job => `
            <article class="job-card">
                <h3>${escapeHTML(job.title)}</h3>
                <p>${escapeHTML(job.description || "")}</p>
                <p><strong>Required Skills:</strong> ${escapeHTML(job.requiredSkills || "Not specified")}</p>
                <p><strong>Experience:</strong> ${job.minExperience ?? 0} years</p>
                <p><strong>Location:</strong> ${escapeHTML(job.location || "Not specified")}</p>
                <p><strong>Employment:</strong> ${escapeHTML(job.employmentType || "Not specified")}</p>
                <p><strong>Salary:</strong> ${escapeHTML(job.salaryRange || "Not specified")}</p>
                <button type="button" onclick="applyForJob(${Number(job.id)})">
                    Apply Now
                </button>
                <p id="application-message-${Number(job.id)}"></p>
            </article>
        `).join("");

    } catch (error) {
        jobsContainer.innerHTML = `<p>${escapeHTML(error.message)}. Please try again.</p>`;
    }
}

async function applyForJob(jobId) {
    const candidateId = sessionStorage.getItem("candidateId");
    const message = document.getElementById(`application-message-${jobId}`);

    if (!candidateId) {
        message.textContent = "Please log in as a candidate before applying.";
        return;
    }

    message.textContent = "Submitting your application...";

    try {
        const response = await fetch(`${API_BASE_URL}/applications`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                candidateId: Number(candidateId),
                jobId: Number(jobId)
            })
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Application failed");
        }

        message.textContent =
            `Application submitted successfully! Match score: ${result.matchScore}%`;

    } catch (error) {
        message.textContent = error.message;
    }
}

function escapeHTML(value) {
    return String(value).replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[character]);
}

loadJobs();
