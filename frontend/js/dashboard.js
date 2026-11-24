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

const dashboardSectionProfiles = {
  donations: "DOADOR",
  interests: "INSTITUICAO",
};

let dashboardProfile = null;

function setDashboardProfile(tipoPerfil) {
  if (tipoPerfil !== "DOADOR" && tipoPerfil !== "INSTITUICAO") return;

  dashboardProfile = tipoPerfil;

  dashboardSidebarButtons.forEach((button) => {
    const requiredProfile = dashboardSectionProfiles[
      button.dataset.dashboardSection
    ];
    if (requiredProfile) button.hidden = requiredProfile !== tipoPerfil;
  });
}

window.setDashboardProfile = setDashboardProfile;

const userMenuButton = document.getElementById("userMenuButton");

const userDropdown = document.getElementById("userDropdown");

function closeUserMenu() {
  if (!userMenuButton || !userDropdown) return;

  userDropdown.classList.remove("open");
  userMenuButton.setAttribute("aria-expanded", "false");
  const accountName = userMenuButton.dataset.accountName || "Andrew";
  userMenuButton.setAttribute(
    "aria-label",
    `Abrir menu da conta de ${accountName}`,
  );
  userDropdown.setAttribute("aria-hidden", "true");
}

function openDashboardSection(sectionName) {
  const selectedSection = document.getElementById(`section-${sectionName}`);
  const requiredProfile = dashboardSectionProfiles[sectionName];

  if (
    !selectedSection ||
    (requiredProfile && requiredProfile !== dashboardProfile)
  ) {
    return;
  }

  dashboardSections.forEach((section) => {
    section.classList.remove("active");
    section.hidden = true;
  });

  dashboardSidebarButtons.forEach((button) => {
    button.classList.remove("active");
    button.setAttribute("aria-pressed", "false");
  });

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
    const accountName = userMenuButton.dataset.accountName || "Andrew";
    userMenuButton.setAttribute("aria-expanded", String(isOpen));
    userMenuButton.setAttribute(
      "aria-label",
      isOpen
        ? `Fechar menu da conta de ${accountName}`
        : `Abrir menu da conta de ${accountName}`,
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

const reviewModal = document.getElementById("reviewModal");
const reviewDonationTitle = document.getElementById("reviewDonationTitle");
const ratingButtons = document.querySelectorAll(".review-stars button");
const submitReview = document.getElementById("submitReview");
const reviewMessage = document.getElementById("reviewMessage");
const reviewComment = document.getElementById("reviewComment");

let selectedRating = 0;
let reviewDonationId = null;
let reviewSuccessCallback = null;
let reviewSession = 0;
let reviewSubmitting = false;
let reviewSubmitted = false;

function resetReviewForm() {
  selectedRating = 0;
  reviewDonationId = null;
  reviewSuccessCallback = null;
  reviewSubmitted = false;

  if (reviewDonationTitle) reviewDonationTitle.textContent = "";
  if (reviewComment) reviewComment.value = "";
  if (reviewMessage) {
    reviewMessage.textContent = "";
    reviewMessage.className = "form-message dashboard-modal-message";
  }

  ratingButtons.forEach((button) => {
    button.classList.remove("active");
    button.setAttribute("aria-pressed", "false");
    button.disabled = reviewSubmitting;
  });
  if (reviewComment) reviewComment.disabled = reviewSubmitting;
  if (submitReview) {
    submitReview.disabled = reviewSubmitting;
    submitReview.textContent = "Enviar avaliação";
  }
}

function showReviewMessage(message, type) {
  if (!reviewMessage) return;
  reviewMessage.textContent = message;
  reviewMessage.className =
    `form-message dashboard-modal-message message-${type}`;
}

window.openDonationReview = (donationId, donationTitle, trigger, onSuccess) => {
  if (!reviewModal || !window.DoarBemApi || !window.openModal) return;

  reviewSession += 1;
  resetReviewForm();
  reviewDonationId = donationId;
  reviewSuccessCallback = onSuccess;
  if (reviewDonationTitle) {
    reviewDonationTitle.textContent = donationTitle || "Doação";
  }
  window.openModal(reviewModal, trigger);
};

reviewModal?.addEventListener("modal:closed", () => {
  reviewSession += 1;
  resetReviewForm();
});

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

submitReview?.addEventListener("click", async () => {
  if (reviewSubmitting) return;

  if (!reviewDonationId) {
    showReviewMessage("Selecione uma doação pelo histórico para avaliar.", "error");
    return;
  }

  if (selectedRating < 1 || selectedRating > 5) {
    showReviewMessage("Selecione uma nota de 1 a 5.", "error");
    return;
  }

  const session = reviewSession;
  const donationId = reviewDonationId;
  const onSuccess = reviewSuccessCallback;
  const api = window.DoarBemApi;

  reviewSubmitting = true;
  submitReview.disabled = true;
  submitReview.textContent = "Enviando...";
  ratingButtons.forEach((button) => {
    button.disabled = true;
  });
  if (reviewComment) reviewComment.disabled = true;

  try {
    try {
      await api.request(
        `/api/doacoes/${encodeURIComponent(donationId)}/avaliacoes`,
        {
          method: "POST",
          body: {
            nota: selectedRating,
            comentario: reviewComment.value.trim() || null,
          },
        },
      );
    } catch (error) {
      if (session === reviewSession && reviewModal.classList.contains("open")) {
        const message =
          error.status === 401
            ? "Sua sessão expirou. Entre novamente para enviar a avaliação."
            : error.status === 403
              ? "Somente participantes da doação podem avaliá-la."
              : error.status === 404
                ? "A doação não foi encontrada."
                : error.status === 409
                  ? "Esta avaliação não está mais disponível ou já foi enviada."
                  : error.message || "Não foi possível enviar a avaliação.";
        showReviewMessage(message, "error");
      }
      return;
    }

    if (session === reviewSession && reviewModal.classList.contains("open")) {
      reviewSubmitted = true;
      showReviewMessage("Avaliação enviada com sucesso.", "success");
    }

    if (typeof onSuccess === "function") {
      try {
        await onSuccess();
      } catch {
        if (session === reviewSession && reviewModal.classList.contains("open")) {
          showReviewMessage(
            "Avaliação enviada, mas não foi possível atualizar o histórico.",
            "info",
          );
        }
      }
    }
  } finally {
    reviewSubmitting = false;
    if (reviewModal.classList.contains("open")) {
      submitReview.disabled = reviewSubmitted;
      submitReview.textContent = "Enviar avaliação";
      ratingButtons.forEach((button) => {
        button.disabled = reviewSubmitted;
      });
      if (reviewComment) reviewComment.disabled = reviewSubmitted;
    }
  }
});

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
