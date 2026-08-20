/* =========================================
   NAVEGAÇÃO DO DASHBOARD
========================================= */

const dashboardNavigationButtons = document.querySelectorAll(
  "[data-dashboard-section]",
);

const dashboardSections = document.querySelectorAll(".dashboard-section");

const dashboardSidebarButtons = document.querySelectorAll(
  ".dashboard-nav-item",
);

const userMenuButton = document.getElementById("userMenuButton");

const userDropdown = document.getElementById("userDropdown");

function closeUserMenu() {
  if (!userMenuButton || !userDropdown) return;

  userDropdown.classList.remove("open");
  userMenuButton.setAttribute("aria-expanded", "false");
  userMenuButton.setAttribute("aria-label", "Abrir menu da conta de Andrew");
  userDropdown.setAttribute("aria-hidden", "true");
}

function openDashboardSection(sectionName) {
  dashboardSections.forEach((section) => {
    section.classList.remove("active");
    section.hidden = true;
  });

  dashboardSidebarButtons.forEach((button) => {
    button.classList.remove("active");
    button.setAttribute("aria-pressed", "false");
  });

  const selectedSection = document.getElementById(`section-${sectionName}`);

  if (!selectedSection) {
    return;
  }

  selectedSection.classList.add("active");
  selectedSection.hidden = false;

  const sidebarButton = document.querySelector(
    `.dashboard-nav-item[data-dashboard-section="${sectionName}"]`,
  );

  if (sidebarButton) {
    sidebarButton.classList.add("active");
    sidebarButton.setAttribute("aria-pressed", "true");
  }

  window.scrollTo({
    top: 0,
    behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches
      ? "auto"
      : "smooth",
  });
}

dashboardSections.forEach((section) => {
  section.hidden = !section.classList.contains("active");
});

dashboardSidebarButtons.forEach((button) => {
  button.setAttribute(
    "aria-pressed",
    String(button.classList.contains("active")),
  );
});

dashboardNavigationButtons.forEach((button) => {
  button.addEventListener("click", (event) => {
    const section = button.dataset.dashboardSection;

    if (!section) {
      return;
    }

    event.preventDefault();

    openDashboardSection(section);

    closeUserMenu();
  });
});

/* =========================================
   MENU DO USUÁRIO
========================================= */

if (userMenuButton && userDropdown) {
  userMenuButton.addEventListener("click", (event) => {
    event.stopPropagation();

    userDropdown.classList.toggle("open");
    const isOpen = userDropdown.classList.contains("open");
    userMenuButton.setAttribute("aria-expanded", String(isOpen));
    userMenuButton.setAttribute(
      "aria-label",
      isOpen
        ? "Fechar menu da conta de Andrew"
        : "Abrir menu da conta de Andrew",
    );
    userDropdown.setAttribute("aria-hidden", String(!isOpen));
  });

  document.addEventListener("click", (event) => {
    if (!userDropdown.contains(event.target)) {
      closeUserMenu();
    }
  });

  document
    .getElementById("nav")
    ?.addEventListener("header-menu:closed", closeUserMenu);
}

/* =========================================
   FILTRAR MINHAS DOAÇÕES
========================================= */

const donationStatusFilter = document.getElementById("donationStatusFilter");

const donationSearch = document.getElementById("myDonationSearch");

const myDonationCards = document.querySelectorAll(".my-donation-card");

function createEmptyState(container, id, message) {
  if (!container) return null;

  const emptyState = document.createElement("p");
  emptyState.id = id;
  emptyState.className = "empty-state";
  emptyState.textContent = message;
  emptyState.setAttribute("role", "status");
  emptyState.hidden = true;
  container.appendChild(emptyState);

  return emptyState;
}

const myDonationsEmpty = createEmptyState(
  document.querySelector(".my-donations-list"),
  "myDonationsEmpty",
  "Nenhuma doação corresponde aos filtros. Ajuste a busca ou selecione outro status.",
);

function filterMyDonations() {
  const status = donationStatusFilter ? donationStatusFilter.value : "ALL";

  const search = donationSearch
    ? donationSearch.value.toLowerCase().trim()
    : "";

  let visibleCards = 0;

  myDonationCards.forEach((card) => {
    const cardStatus = card.dataset.status;

    const text = card.textContent.toLowerCase();

    const statusMatches = status === "ALL" || cardStatus === status;

    const searchMatches = text.includes(search);

    const isVisible = statusMatches && searchMatches;
    card.style.display = isVisible ? "" : "none";
    if (isVisible) visibleCards += 1;
  });

  if (myDonationsEmpty) myDonationsEmpty.hidden = visibleCards > 0;
}

if (donationStatusFilter) {
  donationStatusFilter.addEventListener("change", filterMyDonations);
}

if (donationSearch) {
  donationSearch.addEventListener("input", filterMyDonations);
}

/* =========================================
   FILTRAR INTERESSES
========================================= */

const interestTabs = document.querySelectorAll(".interest-tab");

const interestCards = document.querySelectorAll(".dashboard-interest-card");

const interestsEmpty = createEmptyState(
  document.querySelector(".dashboard-interests-list"),
  "interestsEmpty",
  "Nenhum interesse foi encontrado neste status. Selecione outra opção para continuar.",
);

interestTabs.forEach((tab) => {
  tab.addEventListener("click", () => {
    interestTabs.forEach((item) => {
      item.classList.remove("active");
    });

    tab.classList.add("active");

    interestTabs.forEach((item) => {
      item.setAttribute("aria-pressed", String(item === tab));
    });

    const filter = tab.dataset.interestFilter;

    let visibleCards = 0;

    interestCards.forEach((card) => {
      const cardStatus = card.dataset.interestStatus;

      const isVisible = filter === "ALL" || cardStatus === filter;
      card.style.display = isVisible ? "" : "none";
      if (isVisible) visibleCards += 1;
    });

    if (interestsEmpty) interestsEmpty.hidden = visibleCards > 0;
  });
});

/* =========================================
   INTERESSADOS
========================================= */

const interestedModal = document.getElementById("interestedModal");

const interestedButtons = document.querySelectorAll(".open-interested-modal");

interestedButtons.forEach((button) => {
  button.addEventListener("click", () => {
    openModal(interestedModal, button);
  });
});

const institutionButtons = document.querySelectorAll(".select-institution");

institutionButtons.forEach((button) => {
  button.addEventListener("click", () => {
    institutionButtons.forEach((item) => {
      item.disabled = true;
    });

    button.textContent = "Selecionada";

    button.disabled = false;

    /*
                FUTURAMENTE:

                PATCH /api/doacoes/{id}/negociacao

                {
                    "instituicaoId": 10
                }
            */
  });
});

/* =========================================
   FINALIZAR DOAÇÃO
========================================= */

const finalizeModal = document.getElementById("finalizeModal");

const openFinalizeModal = document.getElementById("openFinalizeModal");

const finalizeConfirmation = document.getElementById("finalizeConfirmation");

const confirmFinalize = document.getElementById("confirmFinalize");

const finalizeMessage = document.getElementById("finalizeMessage");

if (openFinalizeModal) {
  openFinalizeModal.addEventListener("click", () => {
    openModal(finalizeModal, openFinalizeModal);
  });
}

if (confirmFinalize) {
  confirmFinalize.addEventListener("click", () => {
    if (!finalizeConfirmation.checked) {
      finalizeMessage.textContent =
        "Confirme que a instituição recebeu a doação.";

      finalizeMessage.className =
        "form-message dashboard-modal-message message-error";

      return;
    }

    finalizeMessage.textContent = "Doação finalizada com sucesso.";

    finalizeMessage.className =
      "form-message dashboard-modal-message message-success";

    confirmFinalize.disabled = true;

    confirmFinalize.textContent = "Doação finalizada";

    /*
                FUTURAMENTE:

                PATCH /api/doacoes/{id}/finalizar
            */
  });
}

/* =========================================
   AVALIAÇÃO
========================================= */

const reviewModal = document.getElementById("reviewModal");

const openReviewModal = document.getElementById("openReviewModal");

const ratingButtons = document.querySelectorAll(".review-stars button");

const submitReview = document.getElementById("submitReview");

const reviewMessage = document.getElementById("reviewMessage");

const reviewComment = document.getElementById("reviewComment");

let selectedRating = 0;

if (openReviewModal) {
  openReviewModal.addEventListener("click", () => {
    openModal(reviewModal, openReviewModal);
  });
}

ratingButtons.forEach((button) => {
  button.addEventListener("click", () => {
    selectedRating = Number(button.dataset.rating);

    ratingButtons.forEach((ratingButton) => {
      const value = Number(ratingButton.dataset.rating);

      ratingButton.classList.toggle("active", value <= selectedRating);
      ratingButton.setAttribute(
        "aria-pressed",
        String(value === selectedRating),
      );
    });
  });
});

if (submitReview) {
  submitReview.addEventListener("click", () => {
    if (selectedRating === 0) {
      reviewMessage.textContent = "Selecione uma nota de 1 a 5.";

      reviewMessage.className =
        "form-message dashboard-modal-message message-error";

      return;
    }

    const reviewData = {
      nota: selectedRating,

      comentario: reviewComment.value.trim(),
    };

    console.log("Avaliação:", reviewData);

    reviewMessage.textContent = "Avaliação enviada com sucesso.";

    reviewMessage.className =
      "form-message dashboard-modal-message message-success";

    /*
                FUTURAMENTE:

                POST /api/avaliacoes

                {
                    doacaoId,
                    usuarioAvaliadoId,
                    nota,
                    comentario
                }
            */
  });
}

/* =========================================
   NOTIFICAÇÕES
========================================= */

const markAllRead = document.getElementById("markAllRead");

if (markAllRead) {
  markAllRead.addEventListener("click", () => {
    document
      .querySelectorAll(".notification-item.unread")
      .forEach((notification) => {
        notification.classList.remove("unread");

        const dot = notification.querySelector(".notification-dot");

        if (dot) {
          dot.remove();
        }
      });

    const notificationCount = document.querySelector(
      ".notification-header-button small",
    );

    if (notificationCount) {
      notificationCount.style.display = "none";
    }

    markAllRead.disabled = true;
    markAllRead.textContent = "Todas estão lidas";
  });
}

/* =========================================
   PERFIL
========================================= */

const profileForm = document.getElementById("profileForm");

const profileMessage = document.getElementById("profileMessage");

if (profileForm) {
  profileForm.addEventListener("submit", (event) => {
    event.preventDefault();

    const profileData = {
      nome: document.getElementById("profileName").value,

      telefone: document.getElementById("profilePhone").value,

      email: document.getElementById("profileEmail").value,
    };

    console.log("Perfil:", profileData);

    profileMessage.textContent = "Informações atualizadas com sucesso.";

    profileMessage.className = "form-message profile-message message-success";

    /*
                FUTURAMENTE:

                PATCH /api/usuarios/me
            */
  });
}

/* =========================================
   ESC
========================================= */

document.addEventListener("keydown", (event) => {
  if (event.key !== "Escape") {
    return;
  }

  if (userDropdown) {
    closeUserMenu();
  }
});
