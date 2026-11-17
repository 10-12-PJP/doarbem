package br.com.doarbem.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.doarbem.dto.CadastroRequestDTO;
import br.com.doarbem.dto.UsuarioPerfilResponseDTO;
import br.com.doarbem.model.TipoPerfil;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.repository.DoacaoRepository;
import br.com.doarbem.repository.InteresseRepository;
import br.com.doarbem.repository.UsuarioRepository;
import br.com.doarbem.validation.DocumentoValidator;
import br.com.doarbem.dto.AlterarSenhaRequestDTO;
import br.com.doarbem.dto.AtualizarPerfilRequestDTO;
import br.com.doarbem.exception.ConflitoException;
import br.com.doarbem.exception.RecursoNaoEncontradoException;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.SituacaoUsuario;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.StatusInteresse;

@Service 
public class UsuarioService {
    private static final String VERSAO_ATUAL_TERMOS = "1.0";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AvaliacaoService avaliacaoService;
    private final DoacaoRepository doacaoRepository;
    private final InteresseRepository interesseRepository;


    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AvaliacaoService avaliacaoService,
            DoacaoRepository doacaoRepository,
            InteresseRepository interesseRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.avaliacaoService = avaliacaoService;
        this.doacaoRepository = doacaoRepository;
        this.interesseRepository = interesseRepository;
    }

    @Transactional
    public UsuarioModel cadastrar(CadastroRequestDTO dto) {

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

        String documento = normalizarDocumento(dto.getDocumento());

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

    @Transactional(readOnly = true)
    public UsuarioPerfilResponseDTO buscarMeuPerfil(long usuarioId) {
        UsuarioModel usuario = buscarUsuarioAtivoPorId(usuarioId);
        return paraPerfilResponseDTO(usuario);
    }

  @Transactional
public UsuarioPerfilResponseDTO atualizarMeuPerfil(
        long usuarioId,
        AtualizarPerfilRequestDTO dto) {

    if (dto.nome() == null
            && dto.email() == null
            && dto.telefone() == null) {
        throw new IllegalArgumentException(
            "Pelo menos um campo deve ser informado para atualização."
        );
    }

    UsuarioModel usuario = buscarUsuarioAtivoPorId(usuarioId);

    if (dto.nome() != null) {
        String nome = dto.nome().trim();

        if (nome.length() < 3) {
            throw new IllegalArgumentException(
                "O nome deve ter pelo menos 3 caracteres."
            );
        }

        usuario.setNome(nome);
    }

    if (dto.email() != null) {
        String email = dto.email()
            .trim()
            .toLowerCase(Locale.ROOT);

        if (email.isBlank()) {
            throw new IllegalArgumentException(
                "O e-mail não pode ser vazio."
            );
        }

        if (!email.equals(usuario.getEmail())
                && usuarioRepository.existsByEmail(email)) {
            throw new ConflitoException(
                "E-mail já cadastrado."
            );
        }

        usuario.setEmail(email);
    }

    if (dto.telefone() != null) {
        String telefone = dto.telefone().replaceAll("\\D", "");

        if (!telefone.matches("\\d{10,11}")) {
            throw new IllegalArgumentException(
                "O telefone deve conter 10 ou 11 dígitos."
            );
        }

        usuario.setTelefone(telefone);
    }

    UsuarioModel usuarioAtualizado = usuarioRepository.saveAndFlush(usuario); //O "saveAndFlush" força a constraint UNIQUE do banco de dados a ser verificada imediatamente, evitando que a exceção seja lançada apenas no final da transação.
     return paraPerfilResponseDTO(usuarioAtualizado);
    }

    @Transactional 
    public void alterarMinhaSenha(
        long usuarioId, AlterarSenhaRequestDTO dto) {

        if (!dto.novaSenha().equals(dto.confirmacaoNovaSenha())) {
            throw new IllegalArgumentException(
                "A nova senha e a confirmação da nova senha não coincidem."
            );
        }
        int tamanhoEmBytes = dto.novaSenha().getBytes(StandardCharsets.UTF_8).length;
        if (tamanhoEmBytes > 72) {
            throw new IllegalArgumentException(
                "A nova senha não pode ultrapassar 72 bytes em UTF-8."
            );
        }
        
        UsuarioModel usuario = buscarUsuarioAtivoPorId(usuarioId);
        if (!passwordEncoder.matches(dto.senhaAtual(), usuario.getSenhaHash())) {
            throw new IllegalArgumentException(
                "A senha atual está incorreta."
            );
        }

        usuario.setSenhaHash(passwordEncoder.encode(dto.novaSenha()));
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void desativarMinhaConta(Long usuarioId) {
        UsuarioModel usuario = usuarioRepository.findById(usuarioId)
            .orElseThrow(() -> new RecursoNaoEncontradoException(
                "Usuário não encontrado."
            ));

        if (usuario.getSituacao() == SituacaoUsuario.INATIVA) {
            throw new ConflitoException("A conta já está inativa.");
        }

        if (usuario.getTipoPerfil() == TipoPerfil.DOADOR) {
            List<DoacaoModel> doacoesAtivas = doacaoRepository.findByDoador_IdAndStatusIn(
                usuarioId,
                List.of(StatusDoacao.DISPONIVEL, StatusDoacao.EM_NEGOCIACAO)
            );

            for (DoacaoModel doacao : doacoesAtivas) {
                List<InteresseModel> interessesAtivos = interesseRepository.findByDoacao_IdAndStatusInOrderByManifestadoEmAsc(
                    doacao.getId(),
                    List.of(StatusInteresse.PENDENTE,
                        StatusInteresse.SELECIONADO
                    )
                );

                interessesAtivos.forEach(interesse -> 
                    interesse.setStatus(StatusInteresse.CANCELADO) // Cancela interesses de instituições vinculados à doação do doador, pois a doação será cancelada
                );

                interesseRepository.saveAll(interessesAtivos);

                doacao.setStatus(StatusDoacao.CANCELADA);
            }

            doacaoRepository.saveAll(doacoesAtivas);
        }

        if (usuario.getTipoPerfil() == TipoPerfil.INSTITUICAO) {
            List<InteresseModel> interessesPendentes = interesseRepository.findByInstituicao_IdAndStatus(
                usuarioId,
                StatusInteresse.PENDENTE
            );

            interessesPendentes.forEach(interesse -> 
                interesse.setStatus(StatusInteresse.CANCELADO) // Cancela interesses pendentes da instituição, pois a conta será desativada
            );

            interesseRepository.saveAll(interessesPendentes);

            List<InteresseModel> interessesSelecionados = interesseRepository.findByInstituicao_IdAndStatus(
                usuarioId,
                StatusInteresse.SELECIONADO
            );

            for(InteresseModel interesse : interessesSelecionados) {
                DoacaoModel doacao = interesse.getDoacao();

                if(doacao.getStatus() == StatusDoacao.EM_NEGOCIACAO) {
                    interesse.setStatus(StatusInteresse.CANCELADO); // Cancela interesses selecionados da instituição, pois a conta será desativada

                    doacao.setStatus(StatusDoacao.DISPONIVEL);

                    doacaoRepository.save(doacao);
                }
            }
        
            interesseRepository.saveAll(interessesSelecionados);
        }
        
        usuario.setSituacao(SituacaoUsuario.INATIVA);
        usuarioRepository.save(usuario);
    }

    private UsuarioModel buscarUsuarioAtivoPorId(long usuarioId) {
    UsuarioModel usuario = usuarioRepository.findById(usuarioId)
        .orElseThrow(() -> new RecursoNaoEncontradoException(
            "Usuário não encontrado."
        ));

    if (usuario.getSituacao() != SituacaoUsuario.ATIVA) {
        throw new IllegalArgumentException(
            "Usuário está inativo."
        );
    }

    return usuario;
}

    private UsuarioPerfilResponseDTO paraPerfilResponseDTO(UsuarioModel usuario) {
        
        return new UsuarioPerfilResponseDTO(
            usuario.getId(),
            usuario.getNome(),
            mascararDocumento(usuario.getDocumento()),
            usuario.getEmail(),
            usuario.getTelefone(),
            usuario.getTipoPerfil(),
            usuario.getSituacao(),
            usuario.getCriadoEm(),
            avaliacaoService.buscarReputacao(usuario.getId())
        );
    }

    private String mascararDocumento(String documento) {
        if (documento == null) {
            return null;
        }

        if (documento.length() == 11) {
            return "***.***.***-" + documento.substring(9);
        }

        if (documento.length() == 14) {
            return "**.***.***/****-" + documento.substring(12);
        }

         return "********";
    }

    private String normalizarDocumento(String documento) {
        return documento
        .trim()
        .toUpperCase(Locale.ROOT)
        .replace(".", "")
        .replace("/", "")
        .replace("-","")
        .replaceAll("\\s+", "");
    }

}

