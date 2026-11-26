(() => {
  const api = window.DoarBemApi;
  const statusFilter = document.getElementById("donationStatusFilter");
  const donationList = document.querySelector(".my-donations-list");
  const feedback = document.getElementById("myDonationsFeedback");
  const pagination = document.getElementById("myDonationsPagination");
  const editModal = document.getElementById("editDonationModal");
  const editForm = document.getElementById("editDonationForm");
  const editMessage = document.getElementById("editDonationMessage");
  const saveButton = document.getElementById("saveDonationChanges");
  const interestedModal = document.getElementById("interestedModal");
  const interestedDonationTitle = document.getElementById(
    "interestedDonationTitle",
  );
  const interestedDescription = document.getElementById(
    "interestedModalDescription",
  );
  const interestedList = document.getElementById("interestedList");
  const interestedMessage = document.getElementById("interestedMessage");
  const contactModal = document.getElementById("contactModal");
  const contactDonationTitle = document.getElementById("contactDonationTitle");
  const contactMessage = document.getElementById("contactMessage");
  const contactDetails = document.getElementById("contactDetails");
  const contactName = document.getElementById("contactName");
  const contactEmail = document.getElementById("contactEmail");
  const contactPhone = document.getElementById("contactPhone");
  const finalizeModal = document.getElementById("finalizeModal");
  const finalizeDonationTitle = document.getElementById("finalizeDonationTitle");
  const finalizeConfirmation = document.getElementById("finalizeConfirmation");
  const finalizeMessage = document.getElementById("finalizeMessage");
  const confirmFinalize = document.getElementById("confirmFinalize");
  const closeNegotiationModal = document.getElementById(
    "closeNegotiationModal",
  );
  const closeNegotiationDonationTitle = document.getElementById(
    "closeNegotiationDonationTitle",
  );
  const closeNegotiationMessage = document.getElementById(
    "closeNegotiationMessage",
  );
  const confirmCloseNegotiation = document.getElementById(
    "confirmCloseNegotiation",
  );

  const pageSize = 12;
  let pageNumber = 0;
  let editingDonationId = null;
  let actionDonationId = null;

  const categoryLabels = {
    ALIMENTOS: "Alimentos",
    ROUPAS: "Roupas",
    MOVEIS: "Móveis",
    HIGIENE: "Higiene",
    BRINQUEDOS: "Brinquedos",
    OUTROS: "Outros",
  };

  const statusDetails = {
    DISPONIVEL: { label: "Disponível", className: "status-available" },
    EM_NEGOCIACAO: {
      label: "Em negociação",
      className: "status-negotiation",
    },
    FINALIZADA: { label: "Finalizada", className: "status-completed" },
    CANCELADA: { label: "Cancelada", className: "status-cancelled" },
  };

  function showFeedback(message, type = "info") {
    if (!feedback) return;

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

  function createTextElement(tagName, className, text) {
    const element = document.createElement(tagName);
    if (className) element.className = className;
    element.textContent = text;
    return element;
  }

  function createAction(label, className, action) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = className;
    button.dataset.action = action;
    button.textContent = label;
    return button;
  }

  function renderDonation(donation) {
    const status = statusDetails[donation.status] || {
      label: donation.status || "Status desconhecido",
      className: "status-inactive",
    };
    const card = document.createElement("article");
    card.className = "my-donation-card";
    card.dataset.status = donation.status || "";
    card.dataset.donationId = String(donation.id);

    const main = document.createElement("div");
    main.className = "my-donation-main";

    const titleRow = document.createElement("div");
    titleRow.className = "my-donation-title-row";
    const titleGroup = document.createElement("div");
    titleGroup.append(
      createTextElement("span", `status ${status.className}`, status.label),
      createTextElement("h2", "", donation.titulo || "Doação sem título"),
    );
    titleRow.append(titleGroup);

    const location = [donation.bairro, donation.cidade, donation.estado]
      .filter(Boolean)
      .join(", ");
    const metaItems = [
      categoryLabels[donation.categoria] || donation.categoria,
      location,
      `Publicada em ${formatDate(donation.criadoEm)}`,
      `Atualizada em ${formatDate(donation.atualizadoEm)}`,
    ].filter(Boolean);
    const meta = document.createElement("div");
    meta.className = "my-donation-meta";
    metaItems.forEach((item, index) => {
      if (index > 0) meta.append(createTextElement("span", "", "•"));
      meta.append(createTextElement("span", "", item));
    });

    main.append(titleRow, meta);

    if (donation.instituicaoSelecionada?.nome) {
      const selectedInstitution = document.createElement("div");
      selectedInstitution.className = "finished-summary";
      selectedInstitution.append(
        createTextElement("span", "", "Instituição selecionada"),
        createTextElement("strong", "", donation.instituicaoSelecionada.nome),
      );
      main.append(selectedInstitution);
    } else if (Number(donation.quantidadeInteressesPendentes) > 0) {
      const interestSummary = document.createElement("div");
      interestSummary.className = "interest-summary";
      const summary = document.createElement("div");
      const quantity = Number(donation.quantidadeInteressesPendentes);
      summary.append(
        createTextElement(
          "strong",
          "",
          `${quantity} ${quantity === 1 ? "interesse pendente" : "interesses pendentes"}`,
        ),
        createTextElement("span", "", "Aguardando análise."),
      );
      interestSummary.append(summary);
      main.append(interestSummary);
    }

    const actions = document.createElement("div");
    actions.className = "my-donation-actions";
    if (donation.status === "DISPONIVEL") {
      actions.append(
        createAction(
          "Ver interessados",
          "btn btn-primary btn-small",
          "interested",
        ),
      );

      const detailsLink = document.createElement("a");
      detailsLink.className =
        "btn btn-outline btn-small dashboard-outline-button";
      detailsLink.href = `doacao.html?id=${encodeURIComponent(donation.id)}`;
      detailsLink.textContent = "Ver publicação";
      actions.append(
        detailsLink,
        createAction("Editar", "btn btn-primary btn-small", "edit"),
      );
    }

    if (donation.status === "EM_NEGOCIACAO") {
      actions.append(
        createAction("Ver contato", "btn btn-primary btn-small", "contact"),
      );
      actions.append(
        createAction(
          "Ver instituição selecionada",
          "btn btn-outline btn-small dashboard-outline-button",
          "interested",
        ),
        createAction(
          "Cancelar negociação",
          "btn btn-outline btn-small dashboard-outline-button",
          "close-negotiation",
        ),
        createAction(
          "Finalizar doação",
          "btn btn-primary btn-small",
          "finalize",
        ),
      );
    }

    if (["DISPONIVEL", "EM_NEGOCIACAO"].includes(donation.status)) {
      actions.append(
        createAction(
          "Cancelar doação",
          "btn btn-text btn-small dashboard-text-button btn-danger",
          "cancel",
        ),
      );
    }

    if (donation.podeAvaliar === true) {
      actions.append(
        createAction(
          "Avaliar instituição",
          "btn btn-outline btn-small dashboard-outline-button",
          "review",
        ),
      );
    }

    if (actions.childElementCount > 0) main.append(actions);
    card.append(main);
    return card;
  }

  function showInterestedMessage(message, type = "info") {
    if (!interestedMessage) return;

    interestedMessage.textContent = message;
    interestedMessage.dataset.type = type;
    interestedMessage.hidden = !message;
  }

  function renderInterestedInstitution(donation, interest) {
    const item = document.createElement("article");
    item.className = "interested-item";

    const name = interest.razaoSocial || "Instituição";
    const initials = name
      .trim()
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0])
      .join("")
      .toLocaleUpperCase("pt-BR");
    const avatar = createTextElement(
      "div",
      "institution-avatar",
      initials || "I",
    );

    const info = document.createElement("div");
    info.className = "institution-info";
    info.append(createTextElement("strong", "", name));

    const reputation = interest.reputacao;
    const ratingCount = Number(reputation?.quantidadeAvaliacoes || 0);
    const rating = Number(reputation?.media);
    const ratingLabel =
      ratingCount > 0 && Number.isFinite(rating)
        ? `★ ${rating.toFixed(1)} · ${ratingCount} ${ratingCount === 1 ? "avaliação" : "avaliações"}`
        : "Sem avaliações";
    info.append(createTextElement("span", "institution-rating", ratingLabel));

    const metadata = document.createElement("div");
    metadata.className = "interested-item-metadata";
    const interestStatus =
      interest.status === "SELECIONADO"
        ? { label: "Selecionada", className: "status-approved" }
        : { label: "Pendente", className: "status-pending" };
    metadata.append(
      createTextElement(
        "span",
        `status ${interestStatus.className}`,
        interestStatus.label,
      ),
      createTextElement(
        "small",
        "",
        `Manifestado em ${formatDate(interest.manifestadoEm)}`,
      ),
    );
    info.append(metadata);
    item.append(avatar, info);

    if (
      donation.status === "DISPONIVEL" &&
      interest.status === "PENDENTE"
    ) {
      const selectButton = createAction(
        "Selecionar",
        "btn btn-primary btn-small",
        "select-interest",
      );
      selectButton.addEventListener("click", () => {
        selectInterestedInstitution(donation, interest, selectButton);
      });
      item.append(selectButton);
    }

    return item;
  }

  let contactRequestId = 0;

  function clearContactInformation() {
    contactRequestId += 1;
    contactDetails.hidden = true;
    contactName.textContent = "";
    contactEmail.textContent = "";
    contactPhone.textContent = "";
    contactMessage.textContent = "";
    contactMessage.className = "form-message dashboard-modal-message";
  }

  function showContactMessage(message, type = "info") {
    contactMessage.textContent = message;
    contactMessage.className =
      `form-message dashboard-modal-message message-${type}`;
  }

  async function openDonationContact(donationId, title, trigger) {
    const requestId = ++contactRequestId;
    const originalText = trigger.textContent;
    trigger.disabled = true;
    trigger.textContent = "Carregando...";

    contactDonationTitle.textContent = title;
    contactDetails.hidden = true;
    contactName.textContent = "";
    contactEmail.textContent = "";
    contactPhone.textContent = "";
    showContactMessage("Consultando contato...");
    window.openModal(contactModal, trigger);

    try {
      const contact = await api.request(
        `/api/doacoes/${encodeURIComponent(donationId)}/contato`,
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

  contactModal?.addEventListener("modal:closed", clearContactInformation);

  async function openInterestedList(donationId, title, status, trigger) {
    const donation = { id: donationId, title, status };
    interestedDonationTitle.textContent = title;
    interestedDescription.textContent =
      status === "DISPONIVEL"
        ? "Confira os interesses recebidos e selecione uma instituição para iniciar a negociação."
        : "A instituição selecionada iniciou a negociação. Os demais interesses permanecem pendentes.";
    interestedList.replaceChildren();
    showInterestedMessage("Carregando interesses...");
    window.openModal(interestedModal, trigger);

    try {
      const interests = await api.request(
        `/api/doacoes/${encodeURIComponent(donation.id)}/interesses`,
      );

      if (!Array.isArray(interests)) {
        throw new Error("A resposta de interessados veio em formato inválido.");
      }

      interestedList.replaceChildren(
        ...interests.map((interest) =>
          renderInterestedInstitution(donation, interest),
        ),
      );
      showInterestedMessage(
        interests.length === 0 ? "Ainda não há interesses nesta doação." : "",
      );
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para consultar os interessados."
          : error.status === 403
            ? "Somente o doador responsável pode consultar os interessados."
            : error.status === 404
              ? "A doação não foi encontrada. Atualizando a lista."
              : error.message || "Não foi possível carregar os interessados.";
      showInterestedMessage(message, "error");
      if (error.status === 404) await loadDonations();
    }
  }

  async function selectInterestedInstitution(donation, interest, button) {
    const confirmed = window.confirm(
      `Selecionar ${interest.razaoSocial} para esta doação? Isso iniciará a negociação.`,
    );
    if (!confirmed) return;

    button.disabled = true;
    const originalText = button.textContent;
    button.textContent = "Selecionando...";
    showInterestedMessage("Iniciando a negociação...");

    try {
      await api.request(
        `/api/doacoes/${encodeURIComponent(donation.id)}/interesses/${encodeURIComponent(interest.interesseId)}/selecao`,
        { method: "PATCH" },
      );

      window.closeModal(interestedModal);
      if (statusFilter?.value === "DISPONIVEL") statusFilter.value = "";
      pageNumber = 0;
      await loadDonations(
        `Instituição ${interest.razaoSocial} selecionada. A negociação foi iniciada.`,
      );
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para selecionar a instituição."
          : error.status === 403
            ? "Somente o doador responsável pode selecionar a instituição."
            : error.status === 404
              ? "A doação ou o interesse não foi encontrado."
              : error.status === 409
                ? "Este interesse não pode mais ser selecionado. Atualizando a lista."
                : error.message || "Não foi possível selecionar a instituição.";
      showInterestedMessage(message, "error");
      button.disabled = false;
      button.textContent = originalText;
      if (error.status === 404 || error.status === 409) {
        await loadDonations();
      }
    }
  }

  function renderPagination(page) {
    if (!pagination) return;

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
      loadDonations();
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
      loadDonations();
    });

    pagination.append(previous, pageLabel, next);
  }

  async function loadDonations(successMessage = "") {
    if (!api || !donationList) {
      showFeedback("Não foi possível inicializar a integração com a API.", "error");
      return;
    }

    donationList.setAttribute("aria-busy", "true");
    donationList.replaceChildren();
    if (pagination) {
      pagination.replaceChildren();
      pagination.hidden = true;
    }
    showFeedback(successMessage || "Carregando suas doações...");

    const query = new URLSearchParams({
      pagina: String(pageNumber),
      tamanho: String(pageSize),
      ordenacao: "DESC",
    });
    if (statusFilter?.value) query.set("status", statusFilter.value);

    try {
      const page = await api.request(`/api/doacoes/minhas?${query.toString()}`);

      if (page.content.length === 0 && pageNumber > 0 && page.totalPages > 0) {
        pageNumber = page.totalPages - 1;
        await loadDonations(successMessage);
        return;
      }

      pageNumber = page.number;
      page.content.forEach((donation) => {
        donationList.append(renderDonation(donation));
      });
      renderPagination(page);

      if (page.content.length === 0) {
        const emptyMessage = statusFilter?.value
          ? "Nenhuma doação encontrada para este status."
          : "Você ainda não publicou doações.";
        showFeedback(
          successMessage ? `${successMessage} ${emptyMessage}` : emptyMessage,
        );
      } else {
        showFeedback(successMessage);
      }
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para consultar suas doações."
          : error.status === 403
            ? "Somente doadores podem consultar este histórico."
            : error.message || "Não foi possível carregar suas doações.";
      showFeedback(message, "error");
    } finally {
      donationList.setAttribute("aria-busy", "false");
    }
  }

  function showEditMessage(message, type = "error") {
    if (!editMessage) return;

    editMessage.textContent = message;
    editMessage.className = `form-message dashboard-modal-message message-${type}`;
  }

  async function prepareEdit(donationId, trigger) {
    trigger.disabled = true;
    const originalText = trigger.textContent;
    trigger.textContent = "Carregando...";

    try {
      const donation = await api.request(
        `/api/doacoes/${encodeURIComponent(donationId)}`,
      );
      editingDonationId = donation.id;
      editForm.elements.titulo.value = donation.titulo || "";
      editForm.elements.categoria.value = donation.categoria || "";
      editForm.elements.descricao.value = donation.descricao || "";
      editForm.elements.estado.value = donation.estado || "";
      editForm.elements.cidade.value = donation.cidade || "";
      editForm.elements.bairro.value = donation.bairro || "";
      editForm.querySelectorAll(".input-error").forEach((field) => {
        field.classList.remove("input-error");
        field.removeAttribute("aria-invalid");
      });
      if (editMessage) {
        editMessage.textContent = "";
        editMessage.className = "form-message dashboard-modal-message";
      }
      window.openModal(editModal, trigger);
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para editar a doação."
          : error.status === 404
            ? "Esta doação não está mais disponível para edição. A lista será atualizada."
            : error.status === 409
              ? "Somente doações disponíveis podem ser editadas. Atualizando a lista."
            : error.message || "Não foi possível carregar os dados da doação.";
      showFeedback(message, "error");
      if (error.status === 404 || error.status === 409) await loadDonations();
    } finally {
      trigger.disabled = false;
      trigger.textContent = originalText;
    }
  }

  async function cancelDonation(donationId, title, button) {
    const confirmed = window.confirm(
      `Deseja cancelar a doação "${title}"? Os interesses associados também serão encerrados.`,
    );
    if (!confirmed) return;

    button.disabled = true;
    const originalText = button.textContent;
    button.textContent = "Cancelando...";

    try {
      await api.request(
        `/api/doacoes/${encodeURIComponent(donationId)}/cancelamento`,
        { method: "PATCH" },
      );
      await loadDonations("Doação cancelada com sucesso.");
      await window.refreshDashboardSidebarCounts?.();
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para cancelar a doação."
          : error.status === 403
            ? "Você não tem permissão para cancelar esta doação."
            : error.status === 409
              ? "Somente doações disponíveis ou em negociação podem ser canceladas."
            : error.message || "Não foi possível cancelar a doação.";
      showFeedback(message, "error");
      button.disabled = false;
      button.textContent = originalText;
    }
  }

  function setActionModalMessage(element, message, type = "error") {
    element.textContent = message;
    element.className =
      `form-message dashboard-modal-message message-${type}`;
  }

  function resetActionModalMessage(element) {
    element.textContent = "";
    element.className = "form-message dashboard-modal-message";
  }

  function openFinalizeDonation(donationId, title, trigger) {
    actionDonationId = donationId;
    finalizeDonationTitle.textContent = `“${title}”`;
    finalizeConfirmation.checked = false;
    confirmFinalize.disabled = false;
    confirmFinalize.textContent = "Finalizar doação";
    resetActionModalMessage(finalizeMessage);
    window.openModal(finalizeModal, trigger);
  }

  function openCloseNegotiation(donationId, title, trigger) {
    actionDonationId = donationId;
    closeNegotiationDonationTitle.textContent = title;
    confirmCloseNegotiation.disabled = false;
    confirmCloseNegotiation.textContent = "Confirmar cancelamento";
    resetActionModalMessage(closeNegotiationMessage);
    window.openModal(closeNegotiationModal, trigger);
  }

  function refreshNegotiationHistory(successMessage) {
    if (statusFilter?.value === "EM_NEGOCIACAO") {
      statusFilter.value = "";
      pageNumber = 0;
    }
    return loadDonations(successMessage);
  }

  confirmFinalize?.addEventListener("click", async () => {
    if (!actionDonationId) return;

    if (!finalizeConfirmation.checked) {
      setActionModalMessage(
        finalizeMessage,
        "Confirme que a instituição recebeu a doação.",
      );
      return;
    }

    const donationId = actionDonationId;
    confirmFinalize.disabled = true;
    confirmFinalize.textContent = "Finalizando...";
    setActionModalMessage(finalizeMessage, "Registrando a finalização...", "info");

    try {
      await api.request(
        `/api/doacoes/${encodeURIComponent(donationId)}/finalizacao`,
        { method: "PATCH" },
      );
      window.closeModal(finalizeModal);
      await refreshNegotiationHistory(
        "Doação finalizada. Ela foi atualizada no histórico.",
      );
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para finalizar a doação."
          : error.status === 403
            ? "Somente o doador responsável pode finalizar esta doação."
            : error.status === 404
              ? "A doação não foi encontrada."
              : error.status === 409
                ? "A doação não está mais em uma negociação finalizável. Atualizando o histórico."
                : error.message || "Não foi possível finalizar a doação.";
      setActionModalMessage(finalizeMessage, message);
      if (error.status === 404 || error.status === 409) {
        await refreshNegotiationHistory();
      }
    } finally {
      confirmFinalize.disabled = false;
      confirmFinalize.textContent = "Finalizar doação";
    }
  });

  confirmCloseNegotiation?.addEventListener("click", async () => {
    if (!actionDonationId) return;

    const donationId = actionDonationId;
    confirmCloseNegotiation.disabled = true;
    confirmCloseNegotiation.textContent = "Cancelando...";
    setActionModalMessage(
      closeNegotiationMessage,
      "Cancelando a negociação...",
      "info",
    );

    try {
      await api.request(
        `/api/doacoes/${encodeURIComponent(donationId)}/encerramento-negociacao`,
        { method: "PATCH" },
      );
      window.closeModal(closeNegotiationModal);
      await refreshNegotiationHistory(
        "Negociação cancelada. A doação voltou a ficar disponível e os demais interesses foram mantidos.",
      );
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para cancelar a negociação."
          : error.status === 403
            ? "Somente o doador responsável pode cancelar esta negociação."
            : error.status === 404
              ? "A doação não foi encontrada."
              : error.status === 409
                ? "A doação não está mais em uma negociação ativa. Atualizando o histórico."
                : error.message || "Não foi possível cancelar a negociação.";
      setActionModalMessage(closeNegotiationMessage, message);
      if (error.status === 404 || error.status === 409) {
        await refreshNegotiationHistory();
      }
    } finally {
      confirmCloseNegotiation.disabled = false;
      confirmCloseNegotiation.textContent = "Confirmar cancelamento";
    }
  });

  donationList?.addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) return;

    const card = button.closest(".my-donation-card");
    if (!card) return;

    if (button.dataset.action === "edit") {
      await prepareEdit(card.dataset.donationId, button);
    } else if (button.dataset.action === "contact") {
      const title = card.querySelector("h2")?.textContent || "esta doação";
      await openDonationContact(card.dataset.donationId, title, button);
    } else if (button.dataset.action === "review") {
      const title = card.querySelector("h2")?.textContent || "Doação";
      window.openDonationReview?.(
        card.dataset.donationId,
        title,
        button,
        () => loadDonations("Avaliação enviada com sucesso."),
      );
    } else if (button.dataset.action === "interested") {
      const title = card.querySelector("h2")?.textContent || "esta doação";
      await openInterestedList(
        card.dataset.donationId,
        title,
        card.dataset.status,
        button,
      );
    } else if (button.dataset.action === "close-negotiation") {
      const title = card.querySelector("h2")?.textContent || "esta doação";
      openCloseNegotiation(card.dataset.donationId, title, button);
    } else if (button.dataset.action === "finalize") {
      const title = card.querySelector("h2")?.textContent || "esta doação";
      openFinalizeDonation(card.dataset.donationId, title, button);
    } else if (button.dataset.action === "cancel") {
      const title = card.querySelector("h2")?.textContent || "esta doação";
      await cancelDonation(card.dataset.donationId, title, button);
    }
  });

  statusFilter?.addEventListener("change", () => {
    pageNumber = 0;
    loadDonations();
  });

  editForm?.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!editForm.reportValidity()) return;

    const requestBody = Object.fromEntries(new FormData(editForm).entries());
    requestBody.titulo = requestBody.titulo.trim();
    requestBody.descricao = requestBody.descricao.trim();
    requestBody.estado = requestBody.estado.trim().toUpperCase();
    requestBody.cidade = requestBody.cidade.trim();
    requestBody.bairro = requestBody.bairro.trim();

    saveButton.disabled = true;
    saveButton.textContent = "Salvando...";
    showEditMessage("Salvando as alterações...", "info");

    try {
      await api.request(`/api/doacoes/${encodeURIComponent(editingDonationId)}`, {
        method: "PATCH",
        body: requestBody,
      });
      window.closeModal(editModal);
      await loadDonations("Doação atualizada com sucesso.");
    } catch (error) {
      const message =
        error.status === 401
          ? "Sua sessão expirou. Entre novamente para salvar as alterações."
          : error.status === 403
            ? "Somente o doador responsável pode editar esta doação."
            : error.message || "Não foi possível salvar as alterações.";
      showEditMessage(message);
    } finally {
      saveButton.disabled = false;
      saveButton.textContent = "Salvar alterações";
    }
  });

  loadDonations();
})();
