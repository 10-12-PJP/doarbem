(() => {
  const api = window.DoarBemApi;
  const stats = document.getElementById("dashboardStats");
  const feedback = document.getElementById("overviewFeedback");

  function showFeedback(message, type = "info") {
    if (!feedback) return;
    feedback.textContent = message;
    feedback.dataset.type = type;
    feedback.hidden = !message;
  }

  function setMetric(prefix, label, value, detail) {
    document.getElementById(`${prefix}Label`).textContent = label;
    document.getElementById(`${prefix}Value`).textContent = value;
    document.getElementById(`${prefix}Detail`).textContent = detail;
  }

  function formatCount(value) {
    const count = Number(value);
    return new Intl.NumberFormat("pt-BR").format(
      Number.isFinite(count) ? count : 0,
    );
  }

  async function loadOverview() {
    if (!api || !stats) {
      showFeedback("Não foi possível inicializar a integração com a API.", "error");
      if (stats) stats.setAttribute("aria-busy", "false");
      return;
    }

    stats.setAttribute("aria-busy", "true");
    showFeedback("Carregando seu resumo...");

    try {
      const summary = await api.request("/api/usuarios/meu-resumo");

      if (summary.tipoPerfil === "DOADOR") {
        setMetric(
          "overviewPrimary",
          "Doações publicadas",
          formatCount(summary.totalDoacoesPublicadas),
          "Disponíveis, em negociação ou finalizadas",
        );
        setMetric(
          "overviewSecondary",
          "Doações finalizadas",
          formatCount(summary.totalDoacoesFinalizadas),
          "Entregas concluídas",
        );
      } else if (summary.tipoPerfil === "INSTITUICAO") {
        setMetric(
          "overviewPrimary",
          "Interesses manifestados",
          formatCount(summary.totalInteressesManifestados),
          "Todos os status",
        );
        setMetric(
          "overviewSecondary",
          "Interesses selecionados",
          formatCount(summary.totalInteressesSelecionados),
          "Doações em que a instituição foi selecionada",
        );
      } else {
        throw new Error("O perfil não possui uma visão geral disponível.");
      }

      const reputation = Number(summary.mediaReputacao);
      const reviewCount = Number(summary.quantidadeAvaliacoes);
      document.getElementById("overviewReputationValue").textContent =
        new Intl.NumberFormat("pt-BR", {
          minimumFractionDigits: 1,
          maximumFractionDigits: 1,
        }).format(Number.isFinite(reputation) ? reputation : 0);
      document.getElementById("overviewReputationDetail").textContent =
        `${formatCount(reviewCount)} ${reviewCount === 1 ? "avaliação" : "avaliações"}`;
      showFeedback("");
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para consultar seu resumo."
          : error.status === 403
            ? "Este perfil não possui acesso à visão geral."
            : error.status === 404
              ? "Não foi possível localizar seu perfil."
              : error.message || "Não foi possível carregar seu resumo.";
      showFeedback(message, "error");
    } finally {
      stats.setAttribute("aria-busy", "false");
    }
  }

  loadOverview();
})();
