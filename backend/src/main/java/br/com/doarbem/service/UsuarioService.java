package br.com.doarbem.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.doarbem.dto.UsuarioCadastroDTO;
import br.com.doarbem.model.TipoPerfil;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.repository.UsuarioRepository;
import br.com.doarbem.validation.DocumentoValidator;

@Service 
public class UsuarioService {
    private static final String VERSAO_ATUAL_TERMOS = "1.0";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UsuarioModel cadastrar(UsuarioCadastroDTO dto) {

        // 1. Validar aceite dos termos
        if (!dto.isAceitouTermos()) {
            throw new IllegalArgumentException(
                "É obrigatório aceitar os termos."
            );
        }

        // 2. Normalizar e-mail e documento
        String email = dto.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String documento = dto.getDocumento()
                .replaceAll("\\D", "");

        // 3. Validar CPF ou CNPJ
        if (!DocumentoValidator.validar(documento)) {
            throw new IllegalArgumentException(
                "CPF ou CNPJ inválido."
            );
        }

        // 4. Verificar e-mail duplicado
        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                "E-mail já cadastrado."
            );
        }

        // 5. Verificar documento duplicado
        if (usuarioRepository.existsByDocumento(documento)) {
            throw new IllegalArgumentException(
                "Documento já cadastrado."
            );
        }

        // 6. Criar usuário
        UsuarioModel usuario = new UsuarioModel();
        // Verificar nome com menos de 3 letras depois de remover os espaços
        String nome = dto.getNome().trim();
        if (nome.length() < 3) {
            throw new IllegalArgumentException(
                "O nome deve ter pelo menos 3 caracteres."
            );
        }
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setDocumento(documento);
        // Verificar telefone com 10 ou 11 digitos depois de remover os caracteres não numericos
        String telefone = dto.getTelefone().replaceAll("\\D", "");
        if (!telefone.matches("\\d{10,11}")) {
            throw new IllegalArgumentException(
                "O telefone deve conter 10 ou 11 dígitos."
            );
        }
        usuario.setTelefone(telefone);

        // 7. Validar limite maximo de bytes aceitos pelo bcrypt e gerar hash da senha
        String senha = dto.getSenha();
        int tamanhoEmBytes = senha.getBytes(StandardCharsets.UTF_8).length;

        if (tamanhoEmBytes > 72) {
            throw new IllegalArgumentException(
                "A senha não pode ultrapassar 72 bytes em UTF-8."
            );
        }
        usuario.setSenhaHash(
            passwordEncoder.encode(senha)
        );

        // 8. Definir perfil conforme o documento
        if (documento.length() == 11) {
            usuario.setTipoPerfil(TipoPerfil.DOADOR);
        } else {
            usuario.setTipoPerfil(TipoPerfil.INSTITUICAO);
        }

        // 9. Registrar aceite dos termos
        usuario.setTermosAceitosEm(LocalDateTime.now());
        usuario.setVersaoTermos(VERSAO_ATUAL_TERMOS);

        // 10. Salvar usuário
        return usuarioRepository.save(usuario);
    }
}
