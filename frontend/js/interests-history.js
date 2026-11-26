(() => {
  const api = window.DoarBemApi;
  const section = document.getElementById("section-interests");
  const statusFilter = document.getElementById("interestStatusFilter");
  const interestList = document.querySelector(".dashboard-interests-list");
  const feedback = document.getElementById("myInterestsFeedback");
  const pagination = document.getElementById("myInterestsPagination");
  const contactModal = document.getElementById("contactModal");
  const contactDonationTitle = document.getElementById("contactDonationTitle");
  const contactMessage = document.getElementById("contactMessage");
  const contactDetails = document.getElementById("contactDetails");
  const contactName = document.getElementById("contactName");
  const contactEmail = document.getElementById("contactEmail");
  const contactPhone = document.getElementById("contactPhone");
  const pageSize = 12;

  if (!section || !statusFilter || !interestList || !feedback || !pagination) {
    return;
  }

  const categoryLabels = {
    ALIMENTOS: "Alimentos",
    ROUPAS: "Roupas",
    MOVEIS: "Móveis",
    HIGIENE: "Higiene",
    BRINQUEDOS: "Brinquedos",
    OUTROS: "Outros",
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

  const donationStatuses = {
    DISPONIVEL: { label: "Doação disponível", className: "status-available" },
    EM_NEGOCIACAO: {
      label: "Doação em negociação",
      className: "status-negotiation",
    },
    FINALIZADA: { label: "Doação finalizada", className: "status-completed" },
    CANCELADA: { label: "Doação cancelada", className: "status-cancelled" },
  };

  let pageNumber = 0;
  let requestNumber = 0;
  let contactRequestId = 0;

  function createTextElement(tagName, className, text) {
    const element = document.createElement(tagName);
    if (className) element.className = className;
    element.textContent = text;
    return element;
  }

  function showFeedback(message, type = "info") {
    feedback.textContent = message;
    feedback.dataset.type = type;
    feedback.hidden = !message;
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

  function statusBadge(status, definitions, fallback) {
    const details = definitions[status] || {
      label: status || fallback,
      className: "status-inactive",
    };
    return createTextElement("span", `status ${details.className}`, details.label);
  }

  function renderInterest(interest) {
    const card = document.createElement("article");
    card.className = "dashboard-interest-card";
    card.dataset.interestId = String(interest.interesseId);

    const content = document.createElement("div");
    content.className = "interest-card-content";

    const statuses = document.createElement("div");
    statuses.className = "interest-card-statuses";
    statuses.append(
      statusBadge(
        interest.statusInteresse,
        interestStatuses,
        "Status do interesse desconhecido",
      ),
      statusBadge(
        interest.statusDoacao,
        donationStatuses,
        "Status da doação desconhecido",
      ),
    );

    content.append(
      statuses,
      createTextElement("h2", "", interest.titulo || "Doação sem título"),
    );

    const location = [interest.bairro, interest.cidade, interest.estado]
      .filter(Boolean)
      .join(", ");
    const metadata = [
      categoryLabels[interest.categoria] || interest.categoria,
      location,
    ].filter(Boolean);
    const meta = document.createElement("div");
    meta.className = "interest-card-meta";
    metadata.forEach((item, index) => {
      if (index > 0) meta.append(createTextElement("span", "", " • "));
      meta.append(createTextElement("span", "", item));
    });
    content.append(meta);

    const dates = document.createElement("p");
    dates.append(
      createTextElement(
        "span",
        "",
        `Interesse manifestado em ${formatDate(interest.interesseManifestadoEm)}.`,
      ),
    );
    if (interest.interesseAtualizadoEm) {
      dates.append(
        document.createElement("br"),
        createTextElement(
          "span",
          "",
          `Atualizado em ${formatDate(interest.interesseAtualizadoEm)}.`,
        ),
      );
    }
    content.append(dates);
    card.append(content);

    const actions = document.createElement("div");
    actions.className = "interest-card-side";

    if (
      interest.statusInteresse === "SELECIONADO" &&
      interest.statusDoacao === "EM_NEGOCIACAO"
    ) {
      const contactButton = document.createElement("button");
      contactButton.type = "button";
      contactButton.className = "btn btn-primary btn-small";
      contactButton.textContent = "Ver contato";
      contactButton.addEventListener("click", () => {
        openInterestContact(interest, contactButton);
      });
      actions.append(contactButton);
    }

    if (interest.statusDoacao === "DISPONIVEL") {
      const detailsLink = document.createElement("a");
      detailsLink.className =
        "btn btn-outline btn-small dashboard-outline-button";
      detailsLink.href = `doacao.html?id=${encodeURIComponent(interest.doacaoId)}`;
      detailsLink.textContent = "Ver doação";
      actions.append(detailsLink);
    }

    if (interest.statusInteresse === "PENDENTE") {
      const cancelButton = document.createElement("button");
      cancelButton.type = "button";
      cancelButton.className =
        "btn btn-text btn-danger btn-small dashboard-text-button danger";
      cancelButton.textContent = "Retirar interesse";
      cancelButton.addEventListener("click", () => {
        cancelInterest(interest, cancelButton);
      });
      actions.append(cancelButton);
    }

    if (interest.podeAvaliar === true) {
      const reviewButton = document.createElement("button");
      reviewButton.type = "button";
      reviewButton.className =
        "btn btn-outline btn-small dashboard-outline-button";
      reviewButton.textContent = "Avaliar doador";
      reviewButton.addEventListener("click", () => {
        window.openDonationReview?.(
          interest.doacaoId,
          interest.titulo,
          reviewButton,
          () => loadInterests("Avaliação enviada com sucesso."),
        );
      });
      actions.append(reviewButton);
    }

    if (actions.childElementCount > 0) card.append(actions);
    return card;
  }

  function clearContactInformation() {
    contactRequestId += 1;
    if (!contactDetails || !contactName || !contactEmail || !contactPhone) return;

    contactDetails.hidden = true;
    contactName.textContent = "";
    contactEmail.textContent = "";
    contactPhone.textContent = "";
    if (contactMessage) {
      contactMessage.textContent = "";
      contactMessage.className = "form-message dashboard-modal-message";
    }
  }

  function showContactMessage(message, type = "info") {
    if (!contactMessage) return;

    contactMessage.textContent = message;
    contactMessage.className =
      `form-message dashboard-modal-message message-${type}`;
  }

  async function openInterestContact(interest, trigger) {
    if (
      !api ||
      !contactModal ||
      !contactDonationTitle ||
      !contactMessage ||
      !contactDetails ||
      !contactName ||
      !contactEmail ||
      !contactPhone
    ) {
      showFeedback("Não foi possível abrir a consulta de contato.", "error");
      return;
    }

    const requestId = ++contactRequestId;
    const originalText = trigger.textContent;
    trigger.disabled = true;
    trigger.textContent = "Carregando...";

    contactDonationTitle.textContent = interest.titulo || "Doação";
    contactDetails.hidden = true;
    contactName.textContent = "";
    contactEmail.textContent = "";
    contactPhone.textContent = "";
    showContactMessage("Consultando contato...");
    window.openModal(contactModal, trigger);

    try {
      const contact = await api.request(
        `/api/doacoes/${encodeURIComponent(interest.doacaoId)}/contato`,
      );

      if (
        requestId !== contactRequestId ||
        !contactModal.classList.contains("open")
      ) {
        return;
      }

      contactName.textContent = contact.nome || "Não informado";
      contactEmail.textContent = contact.email || "Não informado";
      contactPhone.textContent = contact.telefone || "Não informado";
      contactDetails.hidden = false;
      contactMessage.textContent = "";
      contactMessage.className = "form-message dashboard-modal-message";
    } catch (error) {
      if (
        requestId !== contactRequestId ||
        !contactModal.classList.contains("open")
      ) {
        return;
      }

      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para consultar o contato."
          : error.status === 403
            ? "Somente os participantes da negociação podem consultar este contato."
            : error.status === 404
              ? "A doação não foi encontrada."
              : error.status === 409
                ? "O contato só está disponível durante uma negociação ativa."
                : error.message || "Não foi possível consultar o contato.";
      showContactMessage(message, "error");
    } finally {
      trigger.disabled = false;
      trigger.textContent = originalText;
    }
  }

  function renderPagination(page) {
    pagination.replaceChildren();
    pagination.hidden = page.totalPages <= 1;
    if (pagination.hidden) return;

    const previous = document.createElement("button");
    previous.type = "button";
    previous.textContent = "Anterior";
    previous.disabled = page.first;
    previous.setAttribute("aria-label", "Página anterior");
    previous.addEventListener("click", () => {
      pageNumber = page.number - 1;
      loadInterests();
    });

    const pageLabel = createTextElement(
      "span",
      "",
      `Página ${page.number + 1} de ${page.totalPages}`,
    );
    pageLabel.setAttribute("aria-live", "polite");

    const next = document.createElement("button");
    next.type = "button";
    next.textContent = "Próxima";
    next.disabled = page.last;
    next.setAttribute("aria-label", "Próxima página");
    next.addEventListener("click", () => {
      pageNumber = page.number + 1;
      loadInterests();
    });

    pagination.append(previous, pageLabel, next);
  }

  async function loadInterests(message = "", messageType = "info") {
    if (!api) {
      showFeedback("Não foi possível inicializar a integração com a API.", "error");
      return;
    }

    const currentRequest = ++requestNumber;
    interestList.setAttribute("aria-busy", "true");
    interestList.replaceChildren();
    pagination.replaceChildren();
    pagination.hidden = true;
    showFeedback(message || "Carregando seus interesses...");

    const query = new URLSearchParams({
      pagina: String(pageNumber),
      tamanho: String(pageSize),
      ordenacao: "DESC",
    });
    if (statusFilter.value) query.set("statusInteresse", statusFilter.value);

    try {
      const page = await api.request(`/api/interesses/meus?${query.toString()}`);
      if (currentRequest !== requestNumber) return;
      if (!page || !Array.isArray(page.content)) {
        throw new Error("A resposta do histórico veio em formato inválido.");
      }

      if (page.content.length === 0 && pageNumber > 0 && page.totalPages > 0) {
        pageNumber = page.totalPages - 1;
        await loadInterests(message, messageType);
        return;
      }

      if (page.content.length === 0 && page.totalPages === 0) pageNumber = 0;
      else pageNumber = page.number;

      page.content.forEach((interest) => {
        interestList.append(renderInterest(interest));
      });
      renderPagination(page);

      if (page.content.length === 0) {
        const emptyMessage = statusFilter.value
          ? "Nenhum interesse encontrado para este status."
          : "Você ainda não manifestou interesse em doações.";
        showFeedback(message ? `${message} ${emptyMessage}` : emptyMessage, messageType);
      } else {
        showFeedback(message, messageType);
      }
    } catch (error) {
      if (currentRequest !== requestNumber) return;
      const errorMessage =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para consultar seus interesses."
          : error.status === 403
            ? "Somente instituições podem consultar este histórico."
            : error.status === 404
              ? "O histórico não foi encontrado."
              : error.message || "Não foi possível carregar seus interesses.";
      showFeedback(errorMessage, "error");
    } finally {
      if (currentRequest === requestNumber) {
        interestList.setAttribute("aria-busy", "false");
      }
    }
  }

  async function cancelInterest(interest, button) {
    const title = interest.titulo || "esta doação";
    if (!window.confirm(`Deseja retirar seu interesse em "${title}"?`)) return;

    button.disabled = true;
    button.textContent = "Retirando...";

    try {
      await api.request(
        `/api/interesses/${encodeURIComponent(interest.interesseId)}/cancelamento`,
        { method: "PATCH" },
      );
      await loadInterests("Interesse retirado com sucesso.");
    } catch (error) {
      const errorMessage =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para alterar seus interesses."
          : error.status === 403
            ? "Você não pode cancelar o interesse de outra instituição."
            : error.status === 404
              ? "Este interesse não foi encontrado. Atualizando a lista."
              : error.status === 409
                ? "Somente interesses pendentes podem ser cancelados. Atualizando a lista."
                : error.message || "Não foi possível retirar o interesse.";

      if (error.status === 404 || error.status === 409) {
        await loadInterests();
      }
      showFeedback(errorMessage, "error");
      button.disabled = false;
      button.textContent = "Retirar interesse";
    }
  }

  statusFilter.addEventListener("change", () => {
    pageNumber = 0;
    loadInterests();
  });

  contactModal?.addEventListener("modal:closed", clearContactInformation);

  document
    .querySelectorAll('[data-dashboard-section="interests"]')
    .forEach((button) => {
      button.addEventListener("click", () => loadInterests());
    });

  if (!section.hidden) loadInterests();
})();
