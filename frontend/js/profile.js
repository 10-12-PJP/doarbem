(() => {
  const api = window.DoarBemApi;
  const form = document.getElementById("profileForm");
  const message = document.getElementById("profileMessage");
  const nameInput = document.getElementById("profileName");
  const phoneInput = document.getElementById("profilePhone");
  const emailInput = document.getElementById("profileEmail");
  const documentInput = document.getElementById("profileDocument");
  const typeInput = document.getElementById("profileType");
  const saveButton = document.getElementById("saveProfileButton");
  const editableFields = [nameInput, phoneInput, emailInput].filter(Boolean);

  if (!form || !message) return;

  let profileLoaded = false;
  let profileSaving = false;

  function showMessage(text, type = "info") {
    message.textContent = text;
    message.className = text
      ? `form-message profile-message message-${type}`
      : "form-message profile-message";
  }

  function setFormEnabled(enabled) {
    editableFields.forEach((field) => {
      field.disabled = !enabled;
    });
    if (saveButton) saveButton.disabled = !enabled;
  }

  function formatCount(value) {
    const count = Number(value);
    return new Intl.NumberFormat("pt-BR").format(
      Number.isFinite(count) ? count : 0,
    );
  }

  function formatPhone(value) {
    const digits = String(value || "").replace(/\D/g, "");
    if (digits.length === 11) {
      return `(${digits.slice(0, 2)}) ${digits.slice(2, 7)}-${digits.slice(7)}`;
    }
    if (digits.length === 10) {
      return `(${digits.slice(0, 2)}) ${digits.slice(2, 6)}-${digits.slice(6)}`;
    }
    return value || "";
  }

  function formatDate(value) {
    if (!value) return "Data não informada";
    const [datePart] = String(value).split("T");
    const [year, month, day] = datePart.split("-");
    if (!year || !month || !day) return String(value);
    return `${day}/${month}/${year}`;
  }

  function getInitials(name) {
    const initials = String(name || "")
      .trim()
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0])
      .join("")
      .toLocaleUpperCase("pt-BR");
    return initials || "?";
  }

  function getRoleLabels(tipoPerfil) {
    if (tipoPerfil === "DOADOR") {
      return {
        header: "Doador",
        profile: "Doador / Voluntário",
        nameField: "Nome completo",
        documentField: "CPF",
      };
    }
    if (tipoPerfil === "INSTITUICAO") {
      return {
        header: "Instituição",
        profile: "Instituição",
        nameField: "Nome da instituição",
        documentField: "CNPJ",
      };
    }
    throw new Error("O tipo de perfil recebido não é reconhecido.");
  }

  function updateIdentity(profile, role) {
    const name = profile.nome || "Usuário";
    const firstName = name.trim().split(/\s+/)[0] || name;
    const initials = getInitials(name);

    document.getElementById("dashboardAvatar").textContent = initials;
    document.getElementById("dashboardUserName").textContent = firstName;
    document.getElementById("dashboardUserRole").textContent = role.header;
    document.getElementById("dashboardGreeting").textContent = `Olá, ${firstName}!`;
    document.getElementById("profileSummaryAvatar").textContent = initials;
    document.getElementById("profileSummaryName").textContent = name;
    document.getElementById("profileSummaryRole").textContent = role.profile;
    document.getElementById("profileMainAvatar").textContent = initials;
    document.getElementById("profileDisplayName").textContent = name;
    document.getElementById("profileDisplayRole").textContent = role.profile;

    const userMenuButton = document.getElementById("userMenuButton");
    if (userMenuButton) {
      userMenuButton.dataset.accountName = name;
      userMenuButton.setAttribute(
        "aria-label",
        `Abrir menu da conta de ${name}`,
      );
    }

    document.querySelector('label[for="profileName"]').textContent =
      role.nameField;
    document.querySelector('label[for="profileDocument"]').textContent =
      role.documentField;
    const documentHint = documentInput.parentElement.querySelector(".form-hint");
    if (documentHint) {
      documentHint.textContent = `O ${role.documentField} não pode ser alterado.`;
    }
  }

  function updateReputation(profile) {
    const reputation = profile.reputacao || {};
    const ratingCount = Number(reputation.quantidadeAvaliacoes || 0);
    const rating = Number(reputation.media);
    const hasRating = ratingCount > 0 && Number.isFinite(rating);
    const average = hasRating
      ? new Intl.NumberFormat("pt-BR", {
          minimumFractionDigits: 1,
          maximumFractionDigits: 1,
        }).format(rating)
      : "—";
    const countText = hasRating
      ? `Baseado em ${formatCount(ratingCount)} ${ratingCount === 1 ? "avaliação" : "avaliações"}`
      : "Ainda não recebeu avaliações";

    document.getElementById("profileRatingAverage").textContent = average;
    document.getElementById("profileRatingCount").textContent =
      hasRating ? `• ${formatCount(ratingCount)} ${ratingCount === 1 ? "avaliação" : "avaliações"}` : "• Sem avaliações";
    document.getElementById("profileCardReputationAverage").textContent = average;
    document.getElementById("profileCardReputationCount").textContent = countText;
    document.getElementById("profileReputationStars").setAttribute(
      "aria-label",
      hasRating ? `Reputação média ${average} de 5` : "Sem avaliações",
    );
  }

  function populateProfile(profile) {
    const role = getRoleLabels(profile.tipoPerfil);
    updateIdentity(profile, role);

    nameInput.value = profile.nome || "";
    phoneInput.value = formatPhone(profile.telefone);
    emailInput.value = profile.email || "";
    documentInput.value = profile.documento || "";
    typeInput.value = role.profile;
    document.getElementById("profileCreatedDate").textContent =
      formatDate(profile.criadoEm);

    updateReputation(profile);
  }

  function profileErrorMessage(error, action) {
    if (error.status === 401) {
      return "Sua sessão expirou. Entre novamente para acessar seu perfil.";
    }
    if (error.status === 403) {
      return "Sua conta está inativa ou não pode acessar este perfil.";
    }
    if (error.status === 404) return "Seu perfil não foi encontrado.";
    if (error.status === 409) return "Este e-mail já está cadastrado.";
    return error.message || `Não foi possível ${action} seu perfil.`;
  }

  async function loadProfile() {
    if (!api) {
      showMessage("Não foi possível inicializar a integração com a API.", "error");
      return;
    }

    setFormEnabled(false);
    showMessage("Carregando seu perfil...");

    try {
      const profile = await api.request("/api/usuarios/meu-perfil");
      populateProfile(profile);
      profileLoaded = true;
      setFormEnabled(true);
      showMessage("");
    } catch (error) {
      showMessage(profileErrorMessage(error, "carregar"), "error");
    }
  }

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!profileLoaded || profileSaving || !form.reportValidity()) return;

    const requestBody = {
      nome: nameInput.value.trim(),
      email: emailInput.value.trim(),
      telefone: phoneInput.value.trim(),
    };

    profileSaving = true;
    setFormEnabled(false);
    showMessage("Salvando alterações...");

    try {
      const updatedProfile = await api.request("/api/usuarios/meu-perfil", {
        method: "PATCH",
        body: requestBody,
      });
      populateProfile(updatedProfile);
      showMessage("Perfil atualizado com sucesso.", "success");
    } catch (error) {
      showMessage(profileErrorMessage(error, "atualizar"), "error");
    } finally {
      profileSaving = false;
      setFormEnabled(profileLoaded);
    }
  });

  loadProfile();
})();
