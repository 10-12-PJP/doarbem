(() => {
  const api = window.DoarBemApi;

  const passwordModal = document.getElementById("changePasswordModal");
  const openPasswordButton = document.getElementById("openChangePasswordModal");
  const passwordForm = document.getElementById("changePasswordForm");
  const currentPassword = document.getElementById("currentPassword");
  const newPassword = document.getElementById("newPassword");
  const confirmNewPassword = document.getElementById("confirmNewPassword");
  const passwordMessage = document.getElementById("changePasswordMessage");
  const passwordSubmit = document.getElementById("changePasswordSubmit");
  const passwordFields = [currentPassword, newPassword, confirmNewPassword];

  const deactivateModal = document.getElementById("deactivateAccountModal");
  const openDeactivateButton = document.getElementById(
    "openDeactivateAccountModal",
  );
  const confirmDeactivation = document.getElementById(
    "confirmAccountDeactivation",
  );
  const deactivateMessage = document.getElementById("deactivateAccountMessage");
  const deactivateSubmit = document.getElementById(
    "confirmAccountDeactivationButton",
  );

  let passwordSubmitting = false;
  let passwordSession = 0;
  let deactivationSubmitting = false;
  let deactivationSession = 0;

  function showMessage(element, text, type = "info") {
    if (!element) return;
    element.textContent = text;
    element.className = text
      ? `form-message dashboard-modal-message message-${type}`
      : "form-message dashboard-modal-message";
  }

  function passwordPolicyError(value) {
    if (!value) return "";
    if (
      value.length < 8 ||
      value.length > 72 ||
      new TextEncoder().encode(value).length > 72
    ) {
      return "A nova senha deve ter de 8 a 72 caracteres e no máximo 72 bytes em UTF-8.";
    }
    if (!/\p{L}/u.test(value)) {
      return "A nova senha deve conter pelo menos uma letra.";
    }
    if (!/[0-9]/.test(value)) {
      return "A nova senha deve conter pelo menos um número.";
    }
    if (!/[^\p{L}\p{N}\s]/u.test(value)) {
      return "A nova senha deve conter pelo menos um caractere especial.";
    }
    return "";
  }

  function validatePasswordFields() {
    const policyError = passwordPolicyError(newPassword.value);
    newPassword.setCustomValidity(policyError);
    confirmNewPassword.setCustomValidity(
      confirmNewPassword.value &&
        confirmNewPassword.value !== newPassword.value
        ? "A confirmação deve ser igual à nova senha."
        : "",
    );
  }

  function resetPasswordForm() {
    passwordForm?.reset();
    newPassword?.setCustomValidity("");
    confirmNewPassword?.setCustomValidity("");
    showMessage(passwordMessage, "");
    passwordFields.forEach((field) => {
      if (field) field.disabled = passwordSubmitting;
    });
    if (passwordSubmit) {
      passwordSubmit.disabled = passwordSubmitting;
      passwordSubmit.textContent = "Salvar nova senha";
    }
  }

  function passwordErrorMessage(error) {
    if (error.status === 401) {
      return "Sua sessão expirou. Entre novamente para alterar a senha.";
    }
    if (error.status === 403) {
      return "Sua conta não pode realizar esta operação.";
    }
    return error.message || "Não foi possível alterar a senha.";
  }

  newPassword?.addEventListener("input", validatePasswordFields);
  confirmNewPassword?.addEventListener("input", validatePasswordFields);

  openPasswordButton?.addEventListener("click", () => {
    passwordSession += 1;
    resetPasswordForm();
    window.openModal(passwordModal, openPasswordButton);
  });

  passwordModal?.addEventListener("modal:closed", () => {
    passwordSession += 1;
    resetPasswordForm();
  });

  passwordForm?.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (passwordSubmitting) return;

    validatePasswordFields();
    if (!passwordForm.reportValidity()) return;
    if (!api) {
      showMessage(
        passwordMessage,
        "Não foi possível inicializar a integração com a API.",
        "error",
      );
      return;
    }

    const session = passwordSession;
    passwordSubmitting = true;
    passwordFields.forEach((field) => {
      field.disabled = true;
    });
    passwordSubmit.disabled = true;
    passwordSubmit.textContent = "Salvando...";
    showMessage(passwordMessage, "Alterando sua senha...");

    try {
      await api.request("/api/usuarios/meu-perfil/alterar-senha", {
        method: "PATCH",
        body: {
          senhaAtual: currentPassword.value,
          novaSenha: newPassword.value,
          confirmacaoNovaSenha: confirmNewPassword.value,
        },
      });

      if (
        session === passwordSession &&
        passwordModal.classList.contains("open")
      ) {
        passwordForm.reset();
        newPassword.setCustomValidity("");
        confirmNewPassword.setCustomValidity("");
        showMessage(passwordMessage, "Senha alterada com sucesso.", "success");
      }
    } catch (error) {
      if (
        session === passwordSession &&
        passwordModal.classList.contains("open")
      ) {
        showMessage(passwordMessage, passwordErrorMessage(error), "error");
      }
    } finally {
      passwordSubmitting = false;
      if (passwordModal.classList.contains("open")) {
        passwordFields.forEach((field) => {
          field.disabled = false;
        });
        passwordSubmit.disabled = false;
        passwordSubmit.textContent = "Salvar nova senha";
      }
    }
  });

  function resetDeactivationConfirmation() {
    if (confirmDeactivation) {
      confirmDeactivation.checked = false;
      confirmDeactivation.disabled = deactivationSubmitting;
    }
    showMessage(deactivateMessage, "");
    if (deactivateSubmit) {
      deactivateSubmit.disabled = true;
      deactivateSubmit.textContent = "Desativar minha conta";
    }
  }

  function deactivationErrorMessage(error) {
    if (error.status === 401) {
      return "Sua sessão expirou. Entre novamente para gerenciar sua conta.";
    }
    if (error.status === 403) {
      return "Sua conta não pode realizar esta operação.";
    }
    if (error.status === 404) return "Sua conta não foi encontrada.";
    if (error.status === 409) return "Esta conta já está desativada.";
    return error.message || "Não foi possível desativar a conta.";
  }

  openDeactivateButton?.addEventListener("click", () => {
    deactivationSession += 1;
    resetDeactivationConfirmation();
    window.openModal(deactivateModal, openDeactivateButton);
  });

  deactivateModal?.addEventListener("modal:closed", () => {
    deactivationSession += 1;
    resetDeactivationConfirmation();
  });

  confirmDeactivation?.addEventListener("change", () => {
    if (deactivateSubmit) {
      deactivateSubmit.disabled =
        !confirmDeactivation.checked || deactivationSubmitting;
    }
  });

  deactivateSubmit?.addEventListener("click", async () => {
    if (deactivationSubmitting || !confirmDeactivation.checked) return;
    if (!api) {
      showMessage(
        deactivateMessage,
        "Não foi possível inicializar a integração com a API.",
        "error",
      );
      return;
    }

    const session = deactivationSession;
    deactivationSubmitting = true;
    confirmDeactivation.disabled = true;
    deactivateSubmit.disabled = true;
    deactivateSubmit.textContent = "Desativando...";
    showMessage(deactivateMessage, "Desativando sua conta...");

    try {
      await api.request("/api/usuarios/meu-perfil", { method: "DELETE" });

      showMessage(
        deactivateMessage,
        "Conta desativada. Redirecionando para o login...",
        "success",
      );
      api.clearToken();
      window.setTimeout(() => {
        window.location.replace("login.html");
      }, 900);
    } catch (error) {
      if (
        session === deactivationSession &&
        deactivateModal.classList.contains("open")
      ) {
        showMessage(
          deactivateMessage,
          deactivationErrorMessage(error),
          "error",
        );
      }
      deactivationSubmitting = false;
      confirmDeactivation.disabled = false;
      if (deactivateModal.classList.contains("open")) {
        deactivateSubmit.disabled = !confirmDeactivation.checked;
        deactivateSubmit.textContent = "Desativar minha conta";
      }
    }
  });
})();
