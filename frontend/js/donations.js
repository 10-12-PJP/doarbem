/* ==========================================
   FAVORITOS
========================================== */

const favoriteButtons = document.querySelectorAll(".favorite-button");

function updateFavoriteButton(button) {
    const isActive = button.classList.contains("active");
    const icon = button.querySelector(".icon");

    button.setAttribute("aria-pressed", String(isActive));
    button.setAttribute(
        "aria-label",
        isActive ? "Remover dos favoritos" : "Adicionar aos favoritos",
    );

    if (icon) {
        icon.dataset.icon = isActive ? "heart-filled" : "heart";
    }
}

favoriteButtons.forEach((button) => {
    updateFavoriteButton(button);

    button.addEventListener("click", (event) => {
        event.preventDefault();
        event.stopPropagation();

        button.classList.toggle("active");
        updateFavoriteButton(button);
    });
});

/* ==========================================
   FILTROS MOBILE
========================================== */

const filtersPanel = document.getElementById("filtersPanel");

const filtersOverlay = document.getElementById("filtersOverlay");

const openFilters = document.getElementById("openFilters");

const closeFilters = document.getElementById("closeFilters");

function abrirFiltros() {
    if (!filtersPanel || !filtersOverlay) {
        return;
    }

    filtersPanel.classList.add("open");
    filtersOverlay.classList.add("open");
    openFilters?.setAttribute("aria-expanded", "true");
    closeFilters?.focus();
    syncPageScrollLock();
}

function fecharFiltros() {
    if (!filtersPanel || !filtersOverlay) {
        return;
    }

    filtersPanel.classList.remove("open");
    filtersOverlay.classList.remove("open");
    openFilters?.setAttribute("aria-expanded", "false");
    syncPageScrollLock();
    openFilters?.focus();
}

if (openFilters) {
    openFilters.addEventListener("click", abrirFiltros);
}

if (closeFilters) {
    closeFilters.addEventListener("click", fecharFiltros);
}

if (filtersOverlay) {
    filtersOverlay.addEventListener("click", fecharFiltros);
}

/* ==========================================
   CONTADOR DA DESCRIÇÃO
========================================== */

const description = document.getElementById("description");

const descriptionCount = document.getElementById("descriptionCount");

if (description && descriptionCount) {
    description.addEventListener("input", () => {
        descriptionCount.textContent = description.value.length;
    });
}

/* ==========================================
   FORMULÁRIO DE DOAÇÃO
========================================== */

const donationForm = document.getElementById("donationForm");

const donationFormMessage = document.getElementById("donationFormMessage");

if (donationForm) {
    const requiredFields = Array.from(
        donationForm.querySelectorAll("[required]"),
    );

    requiredFields.forEach((field) => {
        field.addEventListener("input", () => {
            if (!field.checkValidity()) return;

            field.classList.remove("input-error");
            field.removeAttribute("aria-invalid");
        });
    });

    donationForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        const titulo = document.getElementById("donationTitle");

        const categoria = document.getElementById("category");

        const descricao = document.getElementById("description");

        const estado = document.getElementById("state");

        const cidade = document.getElementById("city");

        const bairro = document.getElementById("district");

        const invalidFields = requiredFields.filter((field) => {
            const isEmptyText =
                typeof field.value === "string" && field.value.trim() === "";
            return !field.checkValidity() || isEmptyText;
        });

        requiredFields.forEach((field) => {
            const isInvalid = invalidFields.includes(field);
            field.classList.toggle("input-error", isInvalid);
            if (isInvalid) field.setAttribute("aria-invalid", "true");
            else field.removeAttribute("aria-invalid");
        });

        if (invalidFields.length > 0) {
            exibirMensagemDoacao("Preencha todos os campos obrigatórios.", "error");
            invalidFields[0].focus();
            return;
        }

        if (!DoarBemApi.getToken()) {
            exibirMensagemDoacao(
                "Entre com uma conta de doador para publicar uma doação.",
                "error",
            );
            return;
        }

        const dados = {
            titulo: titulo.value.trim(),
            categoria: categoria.value,
            descricao: descricao.value.trim(),
            estado: estado.value,
            cidade: cidade.value.trim(),
            bairro: bairro.value.trim(),
        };

        const submitButton = donationForm.querySelector('button[type="submit"]');
        const originalButtonText = submitButton?.textContent;

        if (submitButton) {
            submitButton.disabled = true;
            submitButton.textContent = "Publicando...";
        }

        let published = false;

        try {
            const response = await DoarBemApi.request("/api/doacoes", {
                method: "POST",
                body: dados,
            });

            if (!response || response.id === undefined || response.id === null) {
                throw new Error("A API não retornou o ID da doação criada.");
            }

            published = true;
            exibirMensagemDoacao(
                "Doação publicada com sucesso. Abrindo os detalhes...",
                "success",
            );

            window.setTimeout(() => {
                window.location.href =
                    `doacao.html?id=${encodeURIComponent(response.id)}`;
            }, 1000);
        } catch (error) {
            let message = "Não foi possível publicar a doação. Tente novamente.";

            if (error.status === 401) {
                message = "Sua sessão expirou. Entre novamente como doador.";
            } else if (error.status === 403) {
                message = "Somente doadores ativos podem publicar doações.";
            } else if (error.status === 400 && error.message) {
                message = error.message;
            } else if (error instanceof Error && error.message.includes("ID da doação")) {
                message = error.message;
            }

            exibirMensagemDoacao(message, "error");
        } finally {
            if (!published && submitButton) {
                submitButton.disabled = false;
                submitButton.textContent = originalButtonText;
            }
        }
    });
}

function exibirMensagemDoacao(texto, tipo) {
    if (!donationFormMessage) {
        return;
    }

    donationFormMessage.textContent = texto;

    donationFormMessage.className = `form-message donation-form-message message-${tipo}`;
}

/* ==========================================
   GALERIA DA DOAÇÃO
========================================== */

const galleryMain = document.getElementById("galleryMain");

const galleryText = document.getElementById("galleryText");

const galleryThumbnails = document.querySelectorAll(".gallery-thumbnail");

galleryThumbnails.forEach((thumbnail) => {
    thumbnail.setAttribute(
        "aria-pressed",
        String(thumbnail.classList.contains("active")),
    );

    thumbnail.addEventListener("click", () => {
        galleryThumbnails.forEach((item) => {
            item.classList.remove("active");
        });

        thumbnail.classList.add("active");

        galleryThumbnails.forEach((item) => {
            item.setAttribute("aria-pressed", String(item === thumbnail));
        });

        if (!galleryMain || !galleryText) {
            return;
        }

        galleryMain.className = "gallery-main";

        if (thumbnail.classList.contains("food-photo-alt")) {
            galleryMain.classList.add("food-photo-alt");
        } else if (thumbnail.classList.contains("food-photo-light")) {
            galleryMain.classList.add("food-photo-light");
        } else {
            galleryMain.classList.add("food-photo");
        }

        galleryText.textContent = thumbnail.dataset.galleryText;
    });
});

/* ==========================================
   MODAL DE INTERESSE
========================================== */

const interestModal = document.getElementById("interestModal");

const openInterestModal = document.getElementById("openInterestModal");

const confirmInterest = document.getElementById("confirmInterest");

const interestConfirmation = document.getElementById("interestConfirmation");

const interestMessage = document.getElementById("interestMessage");

function abrirModalInteresse() {
    if (!interestModal) {
        return;
    }

    openModal(interestModal, openInterestModal);
}

if (openInterestModal) {
    openInterestModal.addEventListener("click", abrirModalInteresse);
}

if (interestModal) {
    interestModal.addEventListener("modal:closed", () => {
        if (!interestMessage) return;

        interestMessage.className = "form-message modal-message";
        interestMessage.textContent = "";
    });
}

/* ==========================================
   CONFIRMAR INTERESSE
========================================== */

if (confirmInterest) {
    confirmInterest.addEventListener("click", async () => {
        if (!interestConfirmation || !interestConfirmation.checked) {
            interestMessage.textContent =
                "Confirme que representa uma instituição interessada.";

            interestMessage.className = "form-message modal-message message-error";

            return;
        }

        const doacaoId = new URLSearchParams(window.location.search).get("id");

        if (!doacaoId || !/^[1-9]\d*$/.test(doacaoId)) {
            interestMessage.textContent =
                "Não foi possível identificar esta doação.";
            interestMessage.className = "form-message modal-message message-error";
            return;
        }

        if (!DoarBemApi.getToken()) {
            interestMessage.textContent =
                "Somente instituições podem manifestar interesse. Faça login como instituição para continuar.";
            interestMessage.className = "form-message modal-message message-error";
            return;
        }

        confirmInterest.disabled = true;
        confirmInterest.textContent = "Enviando...";

        try {
            await DoarBemApi.request(
                `/api/doacoes/${encodeURIComponent(doacaoId)}/interesses`,
                { method: "POST" },
            );

            interestMessage.textContent = "Interesse registrado com sucesso.";
            interestMessage.className = "form-message modal-message message-success";
            confirmInterest.textContent = "Interesse enviado";

            if (openInterestModal) {
                openInterestModal.disabled = true;
                openInterestModal.textContent = "Interesse registrado";
            }
        } catch (error) {
            if (error.status === 401) {
                interestMessage.textContent =
                    "Sua sessão expirou. Entre novamente como instituição.";
            } else if (error.status === 403) {
                interestMessage.textContent =
                    "Somente instituições ativas podem manifestar interesse.";
            } else if (error.status === 404) {
                interestMessage.textContent =
                    "Esta doação não está mais disponível.";
            } else if (error.status === 409) {
                interestMessage.textContent =
                    "Sua instituição já manifestou interesse nesta doação.";
            } else {
                interestMessage.textContent =
                    "Não foi possível registrar o interesse. Tente novamente.";
            }

            interestMessage.className = "form-message modal-message message-error";
            confirmInterest.disabled = false;
            confirmInterest.textContent = "Confirmar interesse";
        }
    });
}

/* ==========================================
   ESC PARA FECHAR
========================================== */

document.addEventListener("keydown", (event) => {
    if (event.key !== "Escape") {
        return;
    }

    if (filtersPanel?.classList.contains("open")) fecharFiltros();
});

/* ==========================================
   CATÁLOGO DE DOAÇÕES
========================================== */

(() => {
    const grid = document.getElementById("donationsGrid");
    const count = document.getElementById("donationsCount");
    const pagination = document.getElementById("donationsPagination");

    if (!grid || !count || !pagination) return;

    const pageSize = 12;
    let currentPage = 0;
    const searchTerm = document.getElementById("searchDonation");
    const searchCity = document.getElementById("searchCity");
    const stateFilter = document.getElementById("stateFilter");
    const neighborhoodFilter = document.getElementById("bairroFilter");
    const orderSelect = document.getElementById("orderSelect");
    const searchButton = document.getElementById("searchButton");
    const applyFiltersButton = document.getElementById("applyFilters");
    const clearFiltersButton = document.getElementById("clearFilters");

    const categories = {
        ALIMENTOS: { label: "Alimentos", className: "food-photo" },
        ROUPAS: { label: "Roupas", className: "clothes-photo" },
        MOVEIS: { label: "Móveis", className: "furniture-photo" },
        HIGIENE: { label: "Higiene", className: "hygiene-photo" },
        BRINQUEDOS: { label: "Brinquedos", className: "toys-photo" },
        OUTROS: { label: "Outros", className: "other-photo" },
    };

    function createElement(tag, className, text) {
        const element = document.createElement(tag);

        if (className) element.className = className;
        if (text !== undefined) element.textContent = text;

        return element;
    }

    function createDonationCard(donation) {
        const category = categories[donation.categoria] || {
            label: donation.categoria,
            className: "",
        };
        const detailUrl = `doacao.html?id=${encodeURIComponent(donation.id)}`;
        const card = createElement("article", "donation-list-card");

        const photoLink = createElement(
            "a",
            `donation-photo ${category.className}`,
        );
        photoLink.href = detailUrl;
        photoLink.append(
            createElement("span", "donation-category", category.label),
            createElement("span", "photo-placeholder", category.label.toUpperCase()),
        );

        const content = createElement("div", "donation-list-content");
        const meta = createElement("div", "donation-meta");
        const createdAt = new Date(donation.criadoEm);
        const formattedDate = Number.isNaN(createdAt.getTime())
            ? ""
            : createdAt.toLocaleDateString("pt-BR");

        meta.append(
            createElement("span", "status status-available", "Disponível"),
            createElement("span", "", formattedDate),
        );

        const titleLink = createElement("a");
        titleLink.href = detailUrl;
        titleLink.append(createElement("h3", "", donation.titulo));

        const description = createElement(
            "p",
            "donation-description",
            donation.descricao,
        );
        const location = createElement(
            "div",
            "donation-location",
            [donation.bairro, donation.cidade, donation.estado]
                .filter(Boolean)
                .join(", "),
        );

        const footer = createElement("div", "donation-card-footer");
        const donor = createElement("div", "donor-small");
        const donorName = donation.nomeDoador || "";
        const initials = donorName
            .trim()
            .split(/\s+/)
            .filter(Boolean)
            .slice(0, 2)
            .map((part) => part[0])
            .join("")
            .toUpperCase();

        donor.append(
            createElement("div", "donor-avatar", initials),
            createElement("strong", "", donorName),
        );

        const detailsLink = createElement("a", "card-details-link", "Ver detalhes");
        detailsLink.href = detailUrl;

        footer.append(donor, detailsLink);
        content.append(meta, titleLink, description, location, footer);
        card.append(photoLink, content);

        return card;
    }

    function renderPagination(page) {
        pagination.replaceChildren();
        pagination.hidden = page.totalPages <= 1;
        if (pagination.hidden) return;

        const previous = createElement("button", "", "Anterior");
        previous.type = "button";
        previous.disabled = page.first;
        previous.setAttribute("aria-label", "Página anterior");
        previous.addEventListener("click", () => loadDonations(currentPage - 1));

        const label = createElement(
            "span",
            "",
            `Página ${page.number + 1} de ${page.totalPages}`,
        );
        label.setAttribute("aria-live", "polite");

        const next = createElement("button", "", "Próxima");
        next.type = "button";
        next.disabled = page.last;
        next.setAttribute("aria-label", "Próxima página");
        next.addEventListener("click", () => loadDonations(currentPage + 1));

        pagination.append(previous, label, next);
    }

    function showMessage(text) {
        grid.replaceChildren(createElement("p", "empty-state", text));
    }

    async function loadDonations(pageNumber = 0) {
        currentPage = pageNumber;
        grid.setAttribute("aria-busy", "true");
        count.textContent = "…";
        pagination.replaceChildren();
        pagination.hidden = true;
        showMessage("Carregando doações...");

        const params = new URLSearchParams({
            pagina: String(pageNumber),
            tamanho: String(pageSize),
            ordenacao: orderSelect?.value || "DESC",
        });

        const selectedCategory = document.querySelector(
            'input[name="categoria"]:checked',
        );
        const filters = {
            categoria: selectedCategory?.value,
            estado: stateFilter?.value,
            cidade: searchCity?.value.trim(),
            bairro: neighborhoodFilter?.value.trim(),
            termo: searchTerm?.value.trim(),
        };

        Object.entries(filters).forEach(([name, value]) => {
            if (value) params.set(name, value);
        });

        try {
            const page = await DoarBemApi.request(
                `/api/doacoes?${params.toString()}`,
                { requiresAuth: false },
            );

            if (!page || !Array.isArray(page.content)) {
                throw new Error(
                    "A resposta da API de doações está em formato inesperado.",
                );
            }

            count.textContent = String(page.totalElements);
            grid.replaceChildren();

            if (page.content.length === 0) {
                showMessage("Nenhuma doação disponível no momento.");
            } else {
                page.content.forEach((donation) => {
                    grid.appendChild(createDonationCard(donation));
                });
            }

            renderPagination(page);
        } catch (error) {
            count.textContent = "—";
            showMessage(
                error instanceof Error
                    ? `Não foi possível carregar as doações: ${error.message}`
                    : "Não foi possível carregar as doações. Tente novamente.",
            );
        } finally {
            grid.setAttribute("aria-busy", "false");
        }
    }

    searchButton?.addEventListener("click", () => loadDonations(0));
    searchTerm?.addEventListener("keydown", (event) => {
        if (event.key === "Enter") loadDonations(0);
    });
    searchCity?.addEventListener("keydown", (event) => {
        if (event.key === "Enter") loadDonations(0);
    });
    applyFiltersButton?.addEventListener("click", () => {
        loadDonations(0);
        if (filtersPanel?.classList.contains("open")) fecharFiltros();
    });
    orderSelect?.addEventListener("change", () => loadDonations(0));
    clearFiltersButton?.addEventListener("click", () => {
        if (searchTerm) searchTerm.value = "";
        if (searchCity) searchCity.value = "";
        if (stateFilter) stateFilter.value = "";
        if (neighborhoodFilter) neighborhoodFilter.value = "";
        if (orderSelect) orderSelect.value = "DESC";

        document
            .querySelectorAll('input[name="categoria"]')
            .forEach((input) => {
                input.checked = false;
            });

        loadDonations(0);
    });

    loadDonations();
})();

/* ==========================================
   DETALHES DA DOAÇÃO
========================================== */

(() => {
    const detailPage = document.getElementById("donationDetailPage");

    if (!detailPage) return;

    const message = document.getElementById("donationDetailMessage");
    const detailLayout = document.getElementById("donationDetailLayout");
    const relatedSection = document.getElementById("relatedDonationsSection");
    const relatedGrid = document.getElementById("relatedDonationsGrid");

    const categoryLabels = {
        ALIMENTOS: "Alimentos",
        ROUPAS: "Roupas",
        MOVEIS: "Móveis",
        HIGIENE: "Higiene",
        BRINQUEDOS: "Brinquedos",
        OUTROS: "Outros",
    };

    const statusLabels = {
        DISPONIVEL: "Disponível",
        EM_NEGOCIACAO: "Em negociação",
        FINALIZADA: "Finalizada",
        CANCELADA: "Cancelada",
    };

    const categoryPhotoClasses = {
        ALIMENTOS: "food-photo",
        ROUPAS: "clothes-photo",
        MOVEIS: "furniture-photo",
        HIGIENE: "hygiene-photo",
        BRINQUEDOS: "toys-photo",
        OUTROS: "other-photo",
    };

    function setText(id, value) {
        const element = document.getElementById(id);
        if (element) element.textContent = value ?? "";
    }

    function formatDate(value) {
        if (!value) return "Data indisponível";

        const date = new Date(value);
        if (Number.isNaN(date.getTime())) return "Data indisponível";

        return new Intl.DateTimeFormat("pt-BR", {
            dateStyle: "medium",
            timeStyle: "short",
        }).format(date);
    }

    function createRelatedDonationCard(donation) {
        const category =
            categoryLabels[donation.categoria] || donation.categoria || "";

        const card = document.createElement("article");
        card.className = "donation-list-card";

        const photo = document.createElement("div");
        photo.className = "donation-photo";
        const photoClass = categoryPhotoClasses[donation.categoria];
        if (photoClass) photo.classList.add(photoClass);

        const categoryBadge = document.createElement("span");
        categoryBadge.className = "donation-category";
        categoryBadge.textContent = category;

        const photoPlaceholder = document.createElement("span");
        photoPlaceholder.className = "photo-placeholder";
        photoPlaceholder.textContent = category.toLocaleUpperCase("pt-BR");
        photo.append(categoryBadge, photoPlaceholder);

        const content = document.createElement("div");
        content.className = "donation-list-content";

        const meta = document.createElement("div");
        meta.className = "donation-meta";

        const status = document.createElement("span");
        status.className = "status status-available";
        status.textContent = statusLabels[donation.status] || donation.status;

        const date = document.createElement("span");
        date.textContent = formatDate(donation.criadoEm);
        meta.append(status, date);

        const title = document.createElement("h3");
        title.textContent = donation.titulo || "Doação sem título";

        const location = document.createElement("div");
        location.className = "donation-location";
        location.textContent = [donation.bairro, donation.cidade, donation.estado]
            .filter(Boolean)
            .join(", ");

        const link = document.createElement("a");
        link.className = "card-details-link";
        link.href = `doacao.html?id=${encodeURIComponent(donation.id)}`;
        link.textContent = "Ver mais";

        content.append(meta, title, location, link);
        card.append(photo, content);

        return card;
    }

    async function loadRelatedDonations(donationId) {
        if (!relatedSection || !relatedGrid) return;

        try {
            const donations = await DoarBemApi.request(
                `/api/doacoes/${encodeURIComponent(donationId)}/proximas`,
                { requiresAuth: false },
            );

            if (!Array.isArray(donations) || donations.length === 0) {
                relatedSection.hidden = true;
                return;
            }

            relatedGrid.replaceChildren(
                ...donations.slice(0, 3).map(createRelatedDonationCard),
            );
            relatedSection.hidden = false;
        } catch {
            relatedSection.hidden = true;
        }
    }

    function initials(name) {
        return (name || "")
            .trim()
            .split(/\s+/)
            .filter(Boolean)
            .slice(0, 2)
            .map((part) => part[0])
            .join("")
            .toUpperCase();
    }

    function renderReputation(reputation) {
        const count = Number(reputation?.quantidadeAvaliacoes ?? 0);
        const media = reputation?.media;
        const hasRating =
            count > 0 && media !== null && media !== undefined && Number.isFinite(Number(media));
        const stars = document.getElementById("donorRatingStars");
        const starIcon = stars?.querySelector(".icon");

        setText(
            "donorRating",
            hasRating
                ? Number(media).toLocaleString("pt-BR", {
                      minimumFractionDigits: 1,
                      maximumFractionDigits: 1,
                  })
                : "—",
        );
        setText(
            "donorRatingCount",
            count === 0
                ? "Ainda sem avaliações"
                : `${count} ${count === 1 ? "avaliação" : "avaliações"}`,
        );

        if (stars) {
            stars.setAttribute(
                "aria-label",
                hasRating
                    ? `Média ${Number(media).toLocaleString("pt-BR", {
                          minimumFractionDigits: 1,
                          maximumFractionDigits: 1,
                      })} de 5`
                    : "Ainda sem avaliações",
            );
        }

        if (starIcon) starIcon.hidden = !hasRating;
    }

    function showError(text) {
        if (!message) return;

        message.textContent = text;
        message.setAttribute("role", "alert");
        message.hidden = false;
    }

    async function loadDonation() {
        const donationId = new URLSearchParams(window.location.search).get("id");

        if (!donationId || !/^[1-9]\d*$/.test(donationId)) {
            showError("O identificador da doação está ausente ou é inválido.");
            return;
        }

        try {
            const donation = await DoarBemApi.request(
                `/api/doacoes/${encodeURIComponent(donationId)}`,
                { requiresAuth: false },
            );

            const category =
                categoryLabels[donation.categoria] || donation.categoria || "";
            const location = [donation.cidade, donation.estado]
                .filter(Boolean)
                .join(", ");
            const donorName = donation.nomeDoador || "Doador";

            setText("donationBreadcrumbCategory", category);
            setText("donationCategory", category);
            setText("donationStatus", statusLabels[donation.status] || donation.status);
            setText("donationTitle", donation.titulo);
            setText("donationPublishedAt", `Publicado em ${formatDate(donation.criadoEm)}`);
            setText("donationLocation", location);
            setText("donationNeighborhood", donation.bairro);
            setText("donationCity", donation.cidade);
            setText("donationState", donation.estado);
            setText("donationDescription", donation.descricao);
            setText("donationDonorName", donorName);
            setText("donorAvatar", initials(donorName));
            setText("interestDonationTitle", donation.titulo);
            setText("interestDonationLocation", location);
            renderReputation(donation.reputacao);

            document.title = `${donation.titulo} | DoarBem`;

            if (detailLayout) detailLayout.hidden = false;
            if (message) message.hidden = true;
            loadRelatedDonations(donationId);
        } catch (error) {
            showError(
                error?.status === 404
                    ? "Esta doação não foi encontrada ou não está mais disponível."
                    : "Não foi possível carregar os detalhes da doação. Tente novamente.",
            );
        }
    }

    loadDonation();
})();
