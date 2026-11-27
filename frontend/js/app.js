const API_BASE_URL = "http://localhost:8080/api/users";

const loginForm = document.getElementById("loginForm");

if (loginForm) {
    loginForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;
        const message = document.getElementById("message");

        message.textContent = "Checking your credentials...";
        message.style.color = "#91a9ff";

        try {
            const response = await fetch(`${API_BASE_URL}/login`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({ email, password })
            });

            if (!response.ok) {
                if (response.status === 401) {
                    message.textContent = "Incorrect email or password.";
                    message.style.color = "#f87171";
                    return;
                }
                throw new Error("Server error: " + response.status);
            }

            const result = await response.json();

            if (result !== false && result.id) {
                sessionStorage.setItem("authToken", result.token);
                sessionStorage.setItem("userId", result.id);
                sessionStorage.setItem("userName", result.fullName);
                sessionStorage.setItem("userEmail", result.email);
                sessionStorage.setItem("userRole", result.role);

                if (result.candidateId) {
                    sessionStorage.setItem("candidateId", result.candidateId);
                }

                message.textContent = "Login successful!";
                message.style.color = "#4ade80";

                const dashboardPages = {
                    CANDIDATE: "dashboard.html",
                    RECRUITER: "recruiter-dashboard.html",
                    ADMIN: "admin-dashboard.html"
                };

                const destination =
                    dashboardPages[String(result.role).toUpperCase()];

                if (!destination) {
                    throw new Error("Unknown account role.");
                }

                setTimeout(() => {
                    window.location.href = destination;
                }, 1000);
            } else {
                message.textContent = "Incorrect email or password.";
                message.style.color = "#f87171";
            }

        } catch (error) {
            message.textContent = "Cannot connect to server. Check whether Spring Boot is running.";
            message.style.color = "#f87171";
            console.error(error);
        }
    });
}

const registerForm = document.getElementById("registerForm");

if (registerForm) {
    registerForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const fullName = document.getElementById("fullName").value.trim();
        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;
        const role = document.getElementById("role").value;
        const message = document.getElementById("message");

        message.textContent = "Creating your account...";
        message.style.color = "#91a9ff";

        try {
            const response = await fetch(`${API_BASE_URL}/register`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    fullName,
                    email,
                    password,
                    role
                })
            });

            if (!response.ok) {
                const error = await response.text();
                throw new Error(error || "Registration failed");
            }

            const result = await response.json();

            message.textContent = "Account created successfully! Please login.";
            message.style.color = "#4ade80";

            registerForm.reset();

        } catch (error) {
            message.textContent = error.message.includes("already registered")
                ? "This email is already registered."
                : "Registration failed. Check the server and try again.";

            message.style.color = "#f87171";
            console.error(error);
        }
    });
}

const resumeForm = document.getElementById("resumeForm");

if (resumeForm) {
    resumeForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const candidateId = sessionStorage.getItem("candidateId");
        const file = document.getElementById("resumeFile").files[0];
        const message = document.getElementById("message");
        const details = document.getElementById("resumeDetails");

        if (!candidateId) {
            message.textContent = "Please login again before uploading.";
            message.style.color = "#f87171";
            return;
        }

        if (!file || !file.name.toLowerCase().endsWith(".pdf")) {
            message.textContent = "Please select a PDF file.";
            message.style.color = "#f87171";
            return;
        }

        const formData = new FormData();
        formData.append("file", file);

        message.textContent = "Uploading and processing resume...";
        message.style.color = "#91a9ff";
        details.textContent = "";

        try {
            const response = await fetch(
                `http://localhost:8080/api/resumes/upload/${candidateId}`,
                {
                    method: "POST",
                    body: formData
                }
            );

            if (!response.ok) {
                throw new Error(await response.text());
            }

            const resume = await response.json();

            message.textContent = "Resume uploaded successfully!";
            message.style.color = "#4ade80";

            details.innerHTML = `
                <h3>Resume Details</h3>
                <p><strong>File:</strong> ${resume.fileName}</p>
                <p><strong>Resume ID:</strong> ${resume.id}</p>
                <p><strong>Extracted Text:</strong></p>
                <pre></pre>
            `;

            details.querySelector("pre").textContent =
                resume.extractedText || "No text extracted.";

        } catch (error) {
            message.textContent = "Upload failed: " + error.message;
            message.style.color = "#f87171";
            console.error(error);
        }
    });
}

// Hide login and registration links for logged-in users
const isLoggedIn = Boolean(sessionStorage.getItem("userId"));

if (isLoggedIn) {
    document.querySelectorAll(
        'a[href*="login.html"], a[href*="register.html"]'
    ).forEach(link => {
        link.style.display = "none";
    });
}
