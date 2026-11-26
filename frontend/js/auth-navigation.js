(() => {
  const api = window.DoarBemApi;
  const guestNavigation = document.querySelectorAll("[data-auth-guest]");
  const authenticatedNavigation = document.querySelectorAll(
    "[data-authenticated-nav]",
  );

  function updateNavigation() {
    const authenticated = Boolean(api?.getToken());

    guestNavigation.forEach((element) => {
      element.hidden = authenticated;
      element.setAttribute("aria-hidden", String(authenticated));
    });

    authenticatedNavigation.forEach((element) => {
      element.hidden = !authenticated;
      element.setAttribute("aria-hidden", String(!authenticated));
    });
  }

  updateNavigation();
  window.addEventListener("pageshow", updateNavigation);
  window.addEventListener("storage", updateNavigation);

  if (!api) return;

  document.querySelectorAll("[data-logout]").forEach((link) => {
    link.addEventListener("click", () => api.clearToken());
  });
})();
