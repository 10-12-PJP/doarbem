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
   UPLOAD E PREVIEW DE IMAGENS
========================================== */

const donationImages = document.getElementById("donationImages");

const imagePreviewList = document.getElementById("imagePreviewList");

let selectedImages = [];

if (donationImages && imagePreviewList) {
  donationImages.addEventListener("change", (event) => {
    const files = Array.from(event.target.files);

    files.forEach((file) => {
      if (selectedImages.length >= 5) {
        return;
      }

      if (!file.type.startsWith("image/")) {
        return;
      }

      selectedImages.push(file);
    });

    renderImagePreviews();

    donationImages.value = "";
  });
}

function renderImagePreviews() {
  if (!imagePreviewList) {
    return;
  }

  imagePreviewList.innerHTML = "";

  selectedImages.forEach((file, index) => {
    const preview = document.createElement("div");

    preview.classList.add("image-preview");

    const image = document.createElement("img");

    const imageURL = URL.createObjectURL(file);

    image.src = imageURL;

    image.alt = `Imagem ${index + 1} da doação`;

    image.onload = () => {
      URL.revokeObjectURL(imageURL);
    };

    const removeButton = document.createElement("button");

    removeButton.type = "button";

    removeButton.setAttribute("aria-label", "Remover imagem");

    const removeIcon = document.createElement("span");

    removeIcon.className = "icon icon-md";

    removeIcon.dataset.icon = "close";

    removeIcon.setAttribute("aria-hidden", "true");

    removeButton.addEventListener("click", () => {
      selectedImages.splice(index, 1);

      renderImagePreviews();
    });

    preview.appendChild(image);
    removeButton.appendChild(removeIcon);
    preview.appendChild(removeButton);

    imagePreviewList.appendChild(preview);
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

  donationForm.addEventListener("submit", (event) => {
    event.preventDefault();

    const titulo = document.getElementById("donationTitle");

    const categoria = document.getElementById("category");

    const quantidade = document.getElementById("quantity");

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

    const dados = {
      titulo: titulo.value.trim(),

      categoria: categoria.value,

      quantidade: Number(quantidade.value),

      unidade: document.getElementById("unit").value,

      descricao: descricao.value.trim(),

      estado: estado.value,

      cidade: cidade.value.trim(),

      bairro: bairro.value.trim(),
    };

    console.log("Nova doação:", dados);

    console.log("Imagens:", selectedImages);

    exibirMensagemDoacao(
      "Doação validada com sucesso. Quando o backend estiver conectado, ela será enviada para a API.",
      "success",
    );

    /*
            FUTURAMENTE:

            const formData = new FormData();

            formData.append(
                "dados",
                new Blob(
                    [JSON.stringify(dados)],
                    {
                        type: "application/json"
                    }
                )
            );

            selectedImages.forEach(image => {
                formData.append(
                    "imagens",
                    image
                );
            });


            fetch(
                "http://localhost:8080/api/doacoes",
                {
                    method: "POST",
                    body: formData
                }
            );
        */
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
  confirmInterest.addEventListener("click", () => {
    if (!interestConfirmation || !interestConfirmation.checked) {
      interestMessage.textContent =
        "Você precisa confirmar que representa uma instituição interessada.";

      interestMessage.className = "form-message modal-message message-error";

      return;
    }

    /*
                FUTURAMENTE:

                fetch(
                    "/api/doacoes/1/interesses",
                    {
                        method: "POST",
                        headers: {
                            "Authorization":
                                "Bearer " + token
                        }
                    }
                );
            */

    interestMessage.textContent = "Interesse registrado com sucesso.";

    interestMessage.className = "form-message modal-message message-success";

    confirmInterest.disabled = true;

    confirmInterest.textContent = "Interesse enviado";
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
