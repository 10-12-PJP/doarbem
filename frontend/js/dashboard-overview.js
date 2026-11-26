(() => {
  const api = window.DoarBemApi;
  const stats = document.getElementById("dashboardStats");
  const feedback = document.getElementById("overviewFeedback");
  const historyCard = document.querySelector(".recent-donations-card");
  const historyTitle = historyCard?.querySelector(".dashboard-card-header h2");
  const historyDescription = historyCard?.querySelector(
    ".dashboard-card-header p",
  );
  const historyLink = historyCard?.querySelector(".dashboard-link-button");
  const historyLinkLabel = document.getElementById("overviewHistoryLinkLabel");
  const historyList = document.getElementById("overviewHistoryList");
  const historyFeedback = document.getElementById("overviewHistoryFeedback");

  const categoryLabels = {
    ALIMENTOS: "Alimentos",
    ROUPAS: "Roupas",
    MOVEIS: "Móveis",
    HIGIENE: "Higiene",
    BRINQUEDOS: "Brinquedos",
    OUTROS: "Outros",
  };

  const donationStatuses = {
    DISPONIVEL: { label: "Disponível", className: "status-available" },
    EM_NEGOCIACAO: {
      label: "Em negociação",
      className: "status-negotiation",
    },
    FINALIZADA: { label: "Finalizada", className: "status-completed" },
    CANCELADA: { label: "Cancelada", className: "status-cancelled" },
  };

  const interestStatuses = {
    PENDENTE: { label: "Pendente", className: "status-pending" },
    SELECIONADO: { label: "Selecionado", className: "status-approved" },
    NAO_SELECIONADO: {
      label: "Não selecionado",
      className: "status-inactive",
    },
    CANCELADO: { label: "Interesse cancelado", className: "status-cancelled" },
  };

  function showFeedback(message, type = "info") {
    if (!feedback) return;
    feedback.textContent = message;
    feedback.dataset.type = type;
    feedback.hidden = !message;
  }

  function showHistoryFeedback(message, type = "info") {
    if (!historyFeedback) return;
    historyFeedback.textContent = message;
    historyFeedback.dataset.type = type;
    historyFeedback.hidden = !message;
  }

  function createTextElement(tagName, className, text) {
    const element = document.createElement(tagName);
    if (className) element.className = className;
    element.textContent = text;
    return element;
  }

  function formatDate(value) {
    if (!value) return "Data não informada";
    const [datePart, timePart = ""] = String(value).split("T");
    const [year, month, day] = datePart.split("-");
    const [hour, minute] = timePart.split(":");
    if (!year || !month || !day) return String(value);
    const date = `${day}/${month}/${year}`;
    return hour && minute ? `${date} às ${hour}:${minute}` : date;
  }

  function createStatusBadge(status, definitions, fallback) {
    const details = definitions[status] || {
      label: status || fallback,
      className: "status-inactive",
    };
    return createTextElement("span", `status ${details.className}`, details.label);
  }

  function setHistoryHeader(tipoPerfil) {
    if (!historyTitle || !historyDescription || !historyLink) return;

    if (tipoPerfil === "DOADOR") {
      historyTitle.textContent = "Minhas doações";
      historyDescription.textContent = "Publicações mais recentes";
      historyLink.dataset.dashboardSection = "donations";
      if (historyLinkLabel) historyLinkLabel.textContent = "Ver todas";
    } else {
      historyTitle.textContent = "Meus interesses";
      historyDescription.textContent = "Interesses mais recentes da sua instituição";
      historyLink.dataset.dashboardSection = "interests";
      if (historyLinkLabel) historyLinkLabel.textContent = "Ver todos";
    }
  }

  function renderDonationPreview(donation) {
    const item = document.createElement("article");
    item.className = "overview-history-item";

    const info = document.createElement("div");
    info.className = "overview-history-info";
    info.append(
      createTextElement("strong", "", donation.titulo || "Doação sem título"),
    );

    const location = [donation.bairro, donation.cidade, donation.estado]
      .filter(Boolean)
      .join(", ");
    const metadata = [
      categoryLabels[donation.categoria] || donation.categoria,
      location,
      `Publicada em ${formatDate(donation.criadoEm)}`,
    ].filter(Boolean);
    info.append(createTextElement("span", "", metadata.join(" • ")));

    const selectedInstitution = donation.instituicaoSelecionada?.nome;
    const pendingCount = Number(donation.quantidadeInteressesPendentes || 0);
    if (selectedInstitution) {
      info.append(
        createTextElement(
          "small",
          "",
          `Instituição selecionada: ${selectedInstitution}`,
        ),
      );
    } else if (pendingCount > 0) {
      info.append(
        createTextElement(
          "small",
          "",
          `${formatCount(pendingCount)} ${pendingCount === 1 ? "interesse pendente" : "interesses pendentes"}`,
        ),
      );
    }

    const statuses = document.createElement("div");
    statuses.className = "overview-history-statuses";
    statuses.append(
      createStatusBadge(
        donation.status,
        donationStatuses,
        "Status desconhecido",
      ),
    );
    item.append(info, statuses);
    return item;
  }

  function renderInterestPreview(interest) {
    const item = document.createElement("article");
    item.className = "overview-history-item";

    const info = document.createElement("div");
    info.className = "overview-history-info";
    info.append(
      createTextElement("strong", "", interest.titulo || "Doação sem título"),
    );

    const location = [interest.bairro, interest.cidade, interest.estado]
      .filter(Boolean)
      .join(", ");
    const metadata = [
      categoryLabels[interest.categoria] || interest.categoria,
      location,
      `Interesse manifestado em ${formatDate(interest.interesseManifestadoEm)}`,
    ].filter(Boolean);
    info.append(createTextElement("span", "", metadata.join(" • ")));

    const statuses = document.createElement("div");
    statuses.className = "overview-history-statuses";
    statuses.append(
      createStatusBadge(
        interest.statusInteresse,
        interestStatuses,
        "Status do interesse desconhecido",
      ),
      createStatusBadge(
        interest.statusDoacao,
        donationStatuses,
        "Status da doação desconhecido",
      ),
    );
    item.append(info, statuses);
    return item;
  }

  async function loadRecentHistory(tipoPerfil) {
    if (!api || !historyList) {
      showHistoryFeedback(
        "Não foi possível inicializar a prévia do histórico.",
        "error",
      );
      return;
    }

    setHistoryHeader(tipoPerfil);
    historyList.setAttribute("aria-busy", "true");
    historyList.replaceChildren();
    showHistoryFeedback("Carregando itens recentes...");

    const query = new URLSearchParams({
      pagina: "0",
      tamanho: "3",
      ordenacao: "DESC",
    });
    const endpoint =
      tipoPerfil === "DOADOR"
        ? `/api/doacoes/minhas?${query.toString()}`
        : `/api/interesses/meus?${query.toString()}`;

    try {
      const page = await api.request(endpoint);
      if (!page || !Array.isArray(page.content)) {
        throw new Error("A resposta do histórico veio em formato inválido.");
      }

      const items = page.content.slice(0, 3);
      items.forEach((item) => {
        historyList.append(
          tipoPerfil === "DOADOR"
            ? renderDonationPreview(item)
            : renderInterestPreview(item),
        );
      });

      if (items.length === 0) {
        showHistoryFeedback(
          tipoPerfil === "DOADOR"
            ? "Você ainda não publicou doações."
            : "Sua instituição ainda não manifestou interesse em doações.",
        );
      } else {
        showHistoryFeedback("");
      }
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para consultar seus itens recentes."
          : error.status === 403
            ? tipoPerfil === "DOADOR"
              ? "Somente doadores podem consultar este histórico."
              : "Somente instituições podem consultar este histórico."
            : error.message || "Não foi possível carregar os itens recentes.";
      showHistoryFeedback(message, "error");
    } finally {
      historyList.setAttribute("aria-busy", "false");
    }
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

  function updateSidebarCounts(summary) {
    const donationsCount = document.getElementById("donationsNavCount");
    const interestsCount = document.getElementById("interestsNavCount");

    if (donationsCount) {
      donationsCount.textContent = formatCount(summary.totalDoacoesPublicadas);
    }
    if (interestsCount) {
      interestsCount.textContent = formatCount(summary.totalInteressesManifestados);
    }
  }

  window.refreshDashboardSidebarCounts = async () => {
    if (!api) return;

    try {
      const summary = await api.request("/api/usuarios/meu-resumo");
      updateSidebarCounts(summary);
    } catch {
      // Mantém o último contador conhecido se a atualização não estiver disponível.
    }
  };

  async function loadOverview() {
    if (!api || !stats) {
      const message = "Não foi possível inicializar a integração com a API.";
      showFeedback(message, "error");
      showHistoryFeedback(message, "error");
      if (stats) stats.setAttribute("aria-busy", "false");
      if (historyList) historyList.setAttribute("aria-busy", "false");
      return;
    }

    stats.setAttribute("aria-busy", "true");
    showFeedback("Carregando seu resumo...");

    try {
      const summary = await api.request("/api/usuarios/meu-resumo");
      updateSidebarCounts(summary);

      if (summary.tipoPerfil === "DOADOR") {
        window.setDashboardProfile?.(summary.tipoPerfil);
        setHistoryHeader(summary.tipoPerfil);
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
        window.setDashboardProfile?.(summary.tipoPerfil);
        setHistoryHeader(summary.tipoPerfil);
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
      await loadRecentHistory(summary.tipoPerfil);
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
      showHistoryFeedback(message, "error");
      if (historyList) historyList.setAttribute("aria-busy", "false");
    } finally {
      stats.setAttribute("aria-busy", "false");
    }
  }

  loadOverview();
})();
