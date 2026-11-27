#!/bin/bash
set -e

python3 <<'PY'
from pathlib import Path
import re

root = Path("frontend")

# 1. Shared authentication handler
auth = root / "js/auth.js"
auth.write_text(r'''
(function () {
    if (window.__atsAuthInstalled) return;
    window.__atsAuthInstalled = true;

    const originalFetch = window.fetch.bind(window);

    window.fetch = async function (input, init = {}) {
        const url = typeof input === "string" ? input : input.url;
        const headers = new Headers(
            input instanceof Request ? input.headers : undefined
        );

        new Headers(init.headers || {}).forEach((value, key) => {
            headers.set(key, value);
        });

        const token = sessionStorage.getItem("authToken");
        const isBackend = url.includes("localhost:8080") ||
                          url.includes("127.0.0.1:8080");

        if (token && isBackend) {
            headers.set("Authorization", "Bearer " + token);
        }

        const response = await originalFetch(input, {
            ...init,
            headers
        });

        const isLoginRequest = /\/api\/users\/(login|register)(\?|$)/.test(url);

        if (response.status === 401 && token && isBackend && !isLoginRequest) {
            sessionStorage.clear();
            alert("Your session has expired. Please log in again.");
            window.location.href = "login.html";
        }

        return response;
    };
})();
'''.strip() + "\n")

# 2. Update login JavaScript
app = root / "js/app.js"
s = app.read_text()

if 'sessionStorage.setItem("authToken", result.token);' not in s:
    marker = 'sessionStorage.setItem("userId", result.id);'
    if marker not in s:
        raise SystemExit("Could not locate login session storage code.")
    s = s.replace(
        marker,
        'sessionStorage.setItem("authToken", result.token);\n                ' + marker,
        1
    )

old = '''            if (!response.ok) {
                throw new Error("Server error: " + response.status);
            }'''

new = '''            if (!response.ok) {
                if (response.status === 401) {
                    message.textContent = "Incorrect email or password.";
                    message.style.color = "#f87171";
                    return;
                }
                throw new Error("Server error: " + response.status);
            }'''

if old in s:
    s = s.replace(old, new, 1)

app.write_text(s)

# 3. Load auth.js before the existing scripts on every page
pages = list((root / "pages").glob("*.html"))
updated = []

for page in pages:
    html = page.read_text()
    if "../js/auth.js" in html:
        continue

    match = re.search(r"<script\b", html, flags=re.IGNORECASE)
    if not match:
        print("No script tag found:", page)
        continue

    html = html[:match.start()] + '<script src="../js/auth.js"></script>\n' + html[match.start():]
    page.write_text(html)
    updated.append(page.name)

print("Shared auth.js created.")
print("Login now stores the JWT token.")
print("Updated pages:", ", ".join(updated))
print("Frontend authentication integration complete.")
PY

echo
echo "========== VERIFYING FILES =========="
test -f frontend/js/auth.js && echo "PASS: auth.js exists"
grep -n "authToken" frontend/js/app.js
grep -Rl 'js/auth.js' frontend/pages | wc -l

echo
echo "FRONTEND JWT INTEGRATION INSTALLED"
