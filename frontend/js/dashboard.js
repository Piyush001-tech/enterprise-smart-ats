const API_BASE_URL = "http://localhost:8080/api";

async function fetchJSON(url) {
    const response = await fetch(url);

    if (!response.ok) {
        throw new Error(`API request failed: ${response.status}`);
    }

    return response.json();
}

function setText(id, value) {
    const element = document.getElementById(id);
    if (element) element.textContent = value;
}

async function loadDashboard() {
    const candidateId = sessionStorage.getItem("candidateId");
    const name = sessionStorage.getItem("userName") || "Candidate";

    setText("welcomeName", name.split(" ")[0]);
    setText("userName", name);

    document.getElementById("logoutLink").addEventListener("click", function(event) {
        event.preventDefault();
        sessionStorage.clear();
        window.location.href = "../index.html";
    });

    if (!candidateId) {
        setText("resumeAnalysisTitle", "Candidate session not found");
        setText("resumeAnalysisMessage", "Please log in again to view your dashboard.");
        return;
    }

    try {
        const [applications, resumes, candidate, interviews, jobs] =
            await Promise.all([
                fetchJSON(`${API_BASE_URL}/applications/candidate/${candidateId}`),
                fetchJSON(`${API_BASE_URL}/resumes/candidate/${candidateId}`),
                fetchJSON(`${API_BASE_URL}/candidates/${candidateId}`),
                fetchJSON(`${API_BASE_URL}/interviews`),
                fetchJSON(`${API_BASE_URL}/jobs`)
            ]);

        // Applications
        setText("applicationsCount", applications.length);

        // Resume uploads
        setText("resumeUploadsCount", resumes.length);

        // Interviews belonging to this candidate only
        const applicationIds = new Set(
            applications.map(application => Number(application.id))
        );

        const candidateInterviews = interviews.filter(interview =>
            applicationIds.has(Number(interview.applicationId))
        );

        setText("interviewsCount", candidateInterviews.length);

        // Candidate profile completion
        const profileFields = [
            candidate.fullName,
            candidate.email,
            candidate.phone,
            candidate.education,
            candidate.experienceYears,
            candidate.skills
        ];

        const completedFields = profileFields.filter(value =>
            value !== null &&
            value !== undefined &&
            String(value).trim() !== ""
        ).length;

        const profilePercentage = Math.round(
            (completedFields / profileFields.length) * 100
        );

        setText("profileStatus", `${profilePercentage}%`);

        const progressBar = document.getElementById("profileProgressBar");
        if (progressBar) {
            progressBar.style.width = `${profilePercentage}%`;
        }

        setText(
            "profileStatusText",
            profilePercentage === 100 ? "Profile complete" : `${profilePercentage}% completed`
        );

        // Latest resume analysis against the first active job
        if (resumes.length === 0) {
            setText("resumeScoreValue", "--%");
            setText("resumeAnalysisTitle", "No resume uploaded yet");
            setText("resumeAnalysisMessage", "Upload your PDF resume to begin your resume analysis.");
            return;
        }

        const latestResume = [...resumes].sort((a, b) =>
            new Date(b.uploadedAt || 0) - new Date(a.uploadedAt || 0)
        )[0];

        const activeJob = jobs.find(job => job.active !== false);

        if (!activeJob) {
            setText("resumeScoreValue", "--%");
            setText("resumeAnalysisTitle", "No active jobs available");
            setText("resumeAnalysisMessage", "Your resume is uploaded. Check back when jobs are available for matching.");
            return;
        }

        const analysis = await fetchJSON(
            `${API_BASE_URL}/resume-analysis/${latestResume.id}/${activeJob.id}`
        );

        const score = Number(analysis.matchPercentage || 0);

        setText("resumeScoreValue", `${score}%`);
        setText("resumeAnalysisTitle", analysis.recommendation || "Resume analysis complete");
        setText(
            "resumeAnalysisMessage",
            `Your latest resume was compared with ${activeJob.title}.`
        );

    } catch (error) {
        console.error("Dashboard loading error:", error);
        setText("resumeAnalysisTitle", "Unable to load dashboard data");
        setText("resumeAnalysisMessage", error.message);
    }
}

loadDashboard();
