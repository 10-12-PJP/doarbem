/* ==========================================
   MOSTRAR / ESCONDER SENHA
   ========================================= */

const passwordButtons = document.querySelectorAll("[data-password-toggle]");

document.addEventListener("input", (event) => {
    const field = event.target;
    if (
        !(field instanceof HTMLInputElement) ||
        !field.classList.contains("input-error")
    ) {
        return;
    }

    field.classList.remove("input-error");
    field.removeAttribute("aria-invalid");
});

passwordButtons.forEach((button) => {
    button.addEventListener("click", () => {
        const inputId = button.dataset.passwordToggle;
        const input = document.getElementById(inputId);
        if (!input) return;
        if (input.type === "password") {
            input.type = "text";
            button.textContent = "Ocultar";
            button.setAttribute("aria-label", "Ocultar senha");
        } else {
            input.type = "password";
            button.textContent = "Mostrar";
            button.setAttribute("aria-label", "Mostrar senha");
        }
    });
});

/* ==========================================
   SELEÇÃO DO TIPO DE PERFIL
   ========================================= */

const profileOptions = document.querySelectorAll(".profile-option");
const profileInputs = document.querySelectorAll('input[name="tipoPerfil"]');

profileInputs.forEach((input) => {
    input.addEventListener("change", () => {
        profileOptions.forEach((option) => option.classList.remove("active"));
        const selectedOption = input.closest(".profile-option");
        if (selectedOption) selectedOption.classList.add("active");
        atualizarCamposPerfil(input.value);
    });
});

/* ==========================================
   ALTERA CPF / CNPJ
   ========================================= */

function atualizarCamposPerfil(tipoPerfil) {
    const nomeLabel = document.getElementById("nomeLabel");
    const nomeInput = document.getElementById("nome");
    const documentoLabel = document.getElementById("documentoLabel");
    const documentoInput = document.getElementById("documento");
    if (!nomeLabel || !nomeInput || !documentoLabel || !documentoInput) return;

    documentoInput.value = "";
    if (tipoPerfil === "INSTITUICAO") {
        nomeLabel.textContent = "Nome / Razão social";
        nomeInput.placeholder = "Nome da instituição";
        documentoLabel.textContent = "CNPJ";
        documentoInput.placeholder = "12.ABC.345/01DE-35";
    } else {
        nomeLabel.textContent = "Nome completo";
        nomeInput.placeholder = "Digite seu nome completo";
        documentoLabel.textContent = "CPF";
        documentoInput.placeholder = "000.000.000-00";
    }
}

/* ==========================================
   MÁSCARA CPF / CNPJ
   ========================================= */

const documentoInput = document.getElementById("documento");
if (documentoInput) {
    documentoInput.addEventListener("input", () => {
        const perfilSelecionado = document.querySelector(
            'input[name="tipoPerfil"]:checked',
        );
        if (perfilSelecionado && perfilSelecionado.value === "INSTITUICAO") {
            const caracteres = documentoInput.value
                .toUpperCase()
                .replace(/[^A-Z0-9]/g, "");
            const base = caracteres.slice(0, 12);
            const digitosVerificadores = caracteres
                .slice(12)
                .replace(/\D/g, "")
                .slice(0, 2);
            const partes = [
                base.slice(0, 2),
                base.slice(2, 5),
                base.slice(5, 8),
                base.slice(8, 12),
            ];

            let valorFormatado = partes[0];
            if (partes[1]) valorFormatado += `.${partes[1]}`;
            if (partes[2]) valorFormatado += `.${partes[2]}`;
            if (partes[3]) valorFormatado += `/${partes[3]}`;
            if (digitosVerificadores) {
                valorFormatado += `-${digitosVerificadores}`;
            }

            documentoInput.value = valorFormatado;
        } else {
            let valor = documentoInput.value.replace(/\D/g, "");
            valor = valor.slice(0, 11);
            valor = valor.replace(/(\d{3})(\d)/, "$1.$2");
            valor = valor.replace(/(\d{3})(\d)/, "$1.$2");
            valor = valor.replace(/(\d{3})(\d{1,2})$/, "$1-$2");
            documentoInput.value = valor;
        }
    });
}

/* ==========================================
   MÁSCARA TELEFONE
   ========================================= */

const telefoneInput = document.getElementById("telefone");
if (telefoneInput) {
    telefoneInput.addEventListener("input", () => {
        let valor = telefoneInput.value.replace(/\D/g, "");
        valor = valor.slice(0, 11);
        if (valor.length > 10) {
            valor = valor.replace(/^(\d{2})(\d{5})(\d{4})$/, "($1) $2-$3");
        } else {
            valor = valor.replace(/^(\d{2})(\d{4})(\d{0,4})$/, "($1) $2-$3");
        }
        telefoneInput.value = valor;
    });
}

/* ==========================================
   LOGIN
   ========================================= */

const loginForm = document.getElementById("loginForm");

if (loginForm) {
    loginForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        const email = document.getElementById("email");
        const senha = document.getElementById("senha");
        const message = document.getElementById("loginMessage");
        const submitButton = loginForm.querySelector(
            'button[type="submit"]',
        );

        message.className = "form-message";
        email.classList.remove("input-error");
        senha.classList.remove("input-error");
        email.removeAttribute("aria-invalid");
        senha.removeAttribute("aria-invalid");

        if (email.value.trim() === "" || senha.value === "") {
            message.textContent = "Preencha seu e-mail e sua senha.";
            message.classList.add("message-error");

            if (email.value.trim() === "") {
                email.classList.add("input-error");
                email.setAttribute("aria-invalid", "true");
            }

            if (senha.value === "") {
                senha.classList.add("input-error");
                senha.setAttribute("aria-invalid", "true");
            }

            return;
        }

        const buttonText = submitButton.textContent;
        submitButton.disabled = true;
        submitButton.textContent = "Entrando...";

        try {
            const resposta = await DoarBemApi.request("/api/auth/login", {
                method: "POST",
                body: {
                    email: email.value.trim(),
                    senha: senha.value,
                },
                requiresAuth: false,
            });

            if (!resposta || typeof resposta.token !== "string") {
                throw new Error("A API não retornou um token válido.");
            }

            DoarBemApi.setToken(resposta.token);
            window.location.href = "dashboard.html";
        } catch (error) {
            message.textContent =
                error instanceof Error
                    ? error.message
                    : "Não foi possível entrar. Tente novamente.";
            message.classList.add("message-error");
        } finally {
            submitButton.disabled = false;
            submitButton.textContent = buttonText;
        }
    });
}

/* ==========================================
   REGISTRO
   ========================================= */

const registerForm = document.getElementById("registerForm");

if (registerForm) {
    registerForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        const senha = document.getElementById("registerSenha");
        const confirmarSenha = document.getElementById("confirmarSenha");
        const message = document.getElementById("registerMessage");
        const submitButton = registerForm.querySelector(
            'button[type="submit"]',
        );

        message.className = "form-message";
        senha.classList.remove("input-error");
        confirmarSenha.classList.remove("input-error");
        senha.removeAttribute("aria-invalid");
        confirmarSenha.removeAttribute("aria-invalid");

        if (senha.value !== confirmarSenha.value) {
            senha.classList.add("input-error");
            confirmarSenha.classList.add("input-error");
            senha.setAttribute("aria-invalid", "true");
            confirmarSenha.setAttribute("aria-invalid", "true");
            message.textContent = "As senhas informadas não correspondem.";
            message.classList.add("message-error");
            return;
        }

        if (senha.value.length < 8) {
            senha.classList.add("input-error");
            senha.setAttribute("aria-invalid", "true");
            message.textContent = "A senha deve possuir pelo menos 8 caracteres.";
            message.classList.add("message-error");
            return;
        }

        const formData = new FormData(registerForm);
        const dados = {
            nome: formData.get("nome"),
            documento: formData.get("documento"),
            telefone: formData.get("telefone"),
            email: formData.get("email"),
            senha: formData.get("senha"),
            aceitouTermos: formData.get("aceitouTermos") === "true",
        };

        const buttonText = submitButton.textContent;
        submitButton.disabled = true;
        submitButton.textContent = "Criando conta...";

        try {
            const resposta = await DoarBemApi.request("/api/usuarios", {
                method: "POST",
                body: dados,
                requiresAuth: false,
            });

            message.textContent =
              "Conta criada com sucesso! Redirecionando para o login...";
            message.classList.add("message-success");
                    
            window.setTimeout(() => {
              window.location.href = "login.html";
            }, 2000);
        } catch (error) {
            message.textContent =
                error instanceof Error
                    ? error.message
                    : "Não foi possível criar a conta. Tente novamente.";
            message.classList.add("message-error");
            submitButton.disabled = false;
            submitButton.textContent = buttonText;
        }
    });
}
