(() => {
  const api = window.DoarBemApi;
  const authenticated = Boolean(api?.getToken());

  document.querySelectorAll("[data-auth-guest]").forEach((element) => {
    element.hidden = authenticated;
    element.setAttribute("aria-hidden", String(authenticated));
  });

  document.querySelectorAll("[data-authenticated-nav]").forEach((element) => {
    element.hidden = !authenticated;
    element.setAttribute("aria-hidden", String(!authenticated));
  });

  if (!api) return;

  document.querySelectorAll("[data-logout]").forEach((link) => {
    link.addEventListener("click", () => api.clearToken());
  });
})();
