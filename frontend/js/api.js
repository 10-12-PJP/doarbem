(() => {
    const config = window.DOARBEM_CONFIG;

    if (!config || !config.apiBaseUrl) {
        throw new Error("A URL da API não foi configurada.");
    }

    const apiBaseUrl = config.apiBaseUrl.replace(/\/+$/, "");
    const tokenKey = "doarbem.token";

    async function request(
        path,
        { method = "GET", body, requiresAuth = true } = {},
    ) {
        const headers = {};

        if (body !== undefined) {
            headers["Content-Type"] = "application/json";
        }

        const token = sessionStorage.getItem(tokenKey);

        if (requiresAuth && token) {
            headers.Authorization = `Bearer ${token}`;
        }

        const endpoint = path.startsWith("/") ? path : `/${path}`;

        const response = await fetch(`${apiBaseUrl}${endpoint}`, {
            method,
            headers,
            ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
        });

        const contentType = response.headers.get("Content-Type") || "";
        const data =
            response.status === 204
                ? null
                : contentType.includes("application/json")
                    ? await response.json()
                    : await response.text();

        if (!response.ok) {
            const error = new Error(
                data && data.mensagem
                    ? data.mensagem
                    : `A requisição falhou (${response.status}).`,
            );
            error.status = response.status;
            throw error;
        }

        return data;
    }

    function setToken(token) {
        if (typeof token !== "string" || token.trim() === "") {
            throw new TypeError("O token recebido é inválido.");
        }

        sessionStorage.setItem(tokenKey, token);
    }

    function getToken() {
        return sessionStorage.getItem(tokenKey);
    }

    function clearToken() {
        sessionStorage.removeItem(tokenKey);
    }

    window.DoarBemApi = Object.freeze({
        request,
        setToken,
        getToken,
        clearToken,
    });
})();