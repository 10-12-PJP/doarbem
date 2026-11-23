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

  const pageSize = 12;
  let pageNumber = 0;
  let editingDonationId = null;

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

    if (["DISPONIVEL", "EM_NEGOCIACAO"].includes(donation.status)) {
      actions.append(
        createAction(
          "Cancelar doação",
          "btn btn-text btn-small dashboard-text-button",
          "cancel",
        ),
      );
    }

    if (actions.childElementCount > 0) main.append(actions);
    card.append(main);
    return card;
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

  donationList?.addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) return;

    const card = button.closest(".my-donation-card");
    if (!card) return;

    if (button.dataset.action === "edit") {
      await prepareEdit(card.dataset.donationId, button);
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
