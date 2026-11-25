(() => {
  const guardScript = document.currentScript;
  const redirectTo = guardScript?.dataset.redirectTo || "login.html";
  const requiredRole = guardScript?.dataset.requiredRole;
  const tokenKey = "doarbem.token";

  function redirect() {
    document.documentElement.style.display = "none";
    window.location.replace(new URL(redirectTo, window.location.href).href);
  }

  function readTokenClaims(token) {
    const parts = token.split(".");
    if (parts.length !== 3) return null;

    try {
      const payload = parts[1].replace(/-/g, "+").replace(/_/g, "/");
      const decodedPayload = atob(
        payload.padEnd(Math.ceil(payload.length / 4) * 4, "="),
      );
      return JSON.parse(decodedPayload);
    } catch {
      return null;
    }
  }

  let token;
  try {
    token = localStorage.getItem(tokenKey);
  } catch {
    redirect();
    return;
  }

  if (!token) {
    redirect();
    return;
  }

  const claims = readTokenClaims(token);
  const expiration = Number(claims?.exp);

  if (!claims || !Number.isFinite(expiration) || expiration * 1000 <= Date.now()) {
    localStorage.removeItem(tokenKey);
    redirect();
    return;
  }

  if (requiredRole && !claims.roles?.includes(requiredRole)) {
    redirect();
  }
})();
