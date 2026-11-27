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
