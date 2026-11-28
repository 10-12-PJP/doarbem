
package br.com.doarbem;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import br.com.doarbem.dto.InteresseAcaoResponseDTO;
import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.AvaliacaoModel;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.SituacaoUsuario;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.StatusInteresse;
import br.com.doarbem.model.TipoPerfil;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.repository.DoacaoRepository;
import br.com.doarbem.repository.AvaliacaoRepository;
import br.com.doarbem.repository.InteresseRepository;
import br.com.doarbem.repository.UsuarioRepository;
import br.com.doarbem.service.InteresseService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DoarbemApiApplicationTests {

    private record SelecaoApiFixture(
            Long doacaoId,
            Long interesseEscolhidoId,
            Long outroInteresseId,
            Long doadorId,
            Long instituicaoSelecionadaId,
            Long outraInstituicaoId,
            String instituicaoNome,
            String token) {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private DoacaoRepository doacaoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AvaliacaoRepository avaliacaoRepository;

    @Autowired
    private InteresseRepository interesseRepository;

    @Autowired
    private InteresseService interesseService;

    ////////////////////////////////////////////////////////////////////////////////
    /// Testes de autenticação e autorização
    ////////////////////////////////////////////////////////////////////////////////

    // Confirma que tokens expirados são rejeitados com 401.
    @Test
    void deveRetornar401QuandoTokenEstiverExpirado() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(SituacaoUsuario.ATIVA);
        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("doarbem-api")
                .subject(usuario.getId().toString())
                .issuedAt(agora.minusSeconds(120))
                .expiresAt(agora.minusSeconds(60))
                .claim("roles", List.of("ROLE_DOADOR"))
                .build();

        String tokenExpirado = jwtEncoder.encode(
                JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(),
                        claims))
                .getTokenValue();

        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", "Bearer " + tokenExpirado))
                .andExpect(status().isUnauthorized());
    }

    // Confirma que o JWT de uma conta ativa autentica a requisição.
    @Test
    void deveAceitarTokenValidoDeUsuarioAtivo() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(SituacaoUsuario.ATIVA);
        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("doarbem-api")
                .subject(usuario.getId().toString())
                .issuedAt(agora.minusSeconds(60))
                .expiresAt(agora.plusSeconds(300))
                .claim("roles", List.of("ROLE_DOADOR"))
                .build();

        String tokenValido = jwtEncoder.encode(
                JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(),
                        claims))
                .getTokenValue();

        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", "Bearer " + tokenValido))
                .andExpect(status().isMethodNotAllowed());
    }

    // Confirma que uma conta inativa não pode usar nem um JWT ainda válido.
    @Test
    void deveRejeitarTokenValidoDeUsuarioInativo() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(SituacaoUsuario.INATIVA);
        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("doarbem-api")
                .subject(usuario.getId().toString())
                .issuedAt(agora.minusSeconds(60))
                .expiresAt(agora.plusSeconds(300))
                .claim("roles", List.of("ROLE_DOADOR"))
                .build();

        String tokenValido = jwtEncoder.encode(
                JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(),
                        claims))
                .getTokenValue();

        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", "Bearer " + tokenValido))
                .andExpect(status().isUnauthorized());
    }

    // Confirma que a claim "roles" é convertida em authority sem prefixo duplicado.
    @Test
    void deveConverterRoleDoTokenEmAuthority() {
        Jwt jwt = Jwt.withTokenValue("token-de-teste")
                .header("alg", "HS256")
                .claim("roles", List.of("ROLE_DOADOR"))
                .build();

        var autenticacao = jwtAuthenticationConverter.convert(jwt);

        assertNotNull(autenticacao);
        assertTrue(autenticacao.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_DOADOR")));
    }

    private UsuarioModel criarUsuarioTeste(SituacaoUsuario situacao) {
        String identificador = UUID.randomUUID().toString().replace("-", "");
        String documento = String.format(
                "%011d",
                ThreadLocalRandom.current().nextLong(
                        10_000_000_000L,
                        100_000_000_000L));

        UsuarioModel usuario = new UsuarioModel();
        usuario.setNome("Usuário de teste");
        usuario.setDocumento(documento);
        usuario.setEmail("jwt-" + identificador + "@example.com");
        usuario.setTelefone("11999999999");
        usuario.setSenhaHash("hash-de-teste");
        usuario.setTipoPerfil(TipoPerfil.DOADOR);
        usuario.setSituacao(situacao);
        usuario.setTermosAceitosEm(LocalDateTime.now());
        usuario.setVersaoTermos("1.0");

        return usuarioRepository.saveAndFlush(usuario);
    }

    // Confirma que credenciais enviadas via HTTP Basic não autenticam a requisição.
    @Test
    void deveRejeitarAutenticacaoPorHttpBasic() throws Exception {
        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", "Basic dGVzdGU6dGVzdGU="))
                .andExpect(status().isUnauthorized());
    }

    // Confirma que tokens com emissor diferente do configurado são rejeitados.
    @Test
    void deveRejeitarTokenComIssuerIncorreto() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(SituacaoUsuario.ATIVA);
        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("issuer-incorreto")
                .subject(usuario.getId().toString())
                .issuedAt(agora.minusSeconds(60))
                .expiresAt(agora.plusSeconds(300))
                .claim("roles", List.of("ROLE_DOADOR"))
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(),
                        claims))
                .getTokenValue();

        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // Confirma que uma rota protegida exige um token Bearer.
    @Test
    void deveRejeitarRequisicaoSemToken() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());
    }

    // Confirma que um token malformado é rejeitado com 401.
    @Test
    void deveRejeitarTokenMalformado() throws Exception {
        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());
    }

    /////////////////////////////////////////////////////////////////////////////////////
    /// Testes de cadastro de doações
    /////////////////////////////////////////////////////////////////////////////////////

    // Confirma que não é possível cadastrar uma doação sem autenticação.
    @Test
    void deveRejeitarCadastroDeDoacaoSemToken() throws Exception {
        mockMvc.perform(post("/api/doacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "titulo": "Cadeira em bom estado",
                          "categoria": "MOVEIS",
                          "descricao": "Cadeira de madeira conservada e pronta para doação.",
                          "estado": "SP",
                          "cidade": "São Paulo",
                          "bairro": "Pinheiros"
                        }
                        """))
                .andExpect(status().isUnauthorized());
    }

    // Confirma que uma Instituição autenticada não pode cadastrar doações.
    @Test
    void deveRejeitarCadastroDeDoacaoPorInstituicao() throws Exception {
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        mockMvc.perform(post("/api/doacoes")
                .header("Authorization", "Bearer " + gerarToken(instituicao))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "titulo": "Cadeira em bom estado",
                          "categoria": "MOVEIS",
                          "descricao": "Cadeira de madeira conservada e pronta para doação.",
                          "estado": "SP",
                          "cidade": "São Paulo",
                          "bairro": "Pinheiros"
                        }
                        """))
                .andExpect(status().isForbidden());
    }

    // Confirma que um Doador autenticado consegue cadastrar uma doação.
    @Test
    void deveCadastrarDoacaoQuandoDoadorEstiverAutenticado() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(post("/api/doacoes")
                .header("Authorization", "Bearer " + gerarToken(doador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "titulo": "Cadeira em bom estado",
                          "categoria": "MOVEIS",
                          "descricao": "Cadeira de madeira conservada e pronta para doação.",
                          "estado": "SP",
                          "cidade": "São Paulo",
                          "bairro": "Pinheiros"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                        .andExpect(jsonPath("$.nomeDoador").value("Usuário de teste"))
                        .andExpect(jsonPath("$.status").value("DISPONIVEL"));
    }

    // Confirma que os campos do DTO são validados antes de cadastrar.
    @Test
    void deveRejeitarCadastroDeDoacaoComDadosInvalidos() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(post("/api/doacoes")
                .header("Authorization", "Bearer " + gerarToken(doador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "titulo": "Abc",
                          "categoria": "MOVEIS",
                          "descricao": "Cadeira de madeira conservada e pronta para doação.",
                          "estado": "SP",
                          "cidade": "São Paulo",
                          "bairro": "Pinheiros"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    /////////////////////////////////////////////////////////////////////////////////////
    /// Testes de consulta de doações
    /////////////////////////////////////////////////////////////////////////////////////

    // Confirma que visitantes podem consultar o catálogo sem token.
    @Test
    void devePermitirConsultaPublicaDeDoacoes() throws Exception {
        mockMvc.perform(get("/api/doacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.number").value(0));
    }

    // Confirma que o catálogo público retorna apenas doações disponíveis.
    @Test
    void deveListarSomenteDoacoesDisponiveis() throws Exception {
        long disponiveisAntes = contarDoacoesDisponiveis();
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        criarDoacaoTeste(doador, StatusDoacao.DISPONIVEL);
        criarDoacaoTeste(doador, StatusDoacao.EM_NEGOCIACAO);

        mockMvc.perform(get("/api/doacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(disponiveisAntes + 1))
                .andExpect(jsonPath("$.content[0].titulo").value("Doação de teste"))
                .andExpect(jsonPath("$.content[0].nomeDoador").value("Usuário de teste"))
                .andExpect(jsonPath("$.content[0].status").value("DISPONIVEL"));
    }

    @Test
    void deveRetornarReputacaoSemAvaliacoesNoDetalheDaDoacao()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(get("/api/doacoes/{id}", doacao.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reputacao.media").value(nullValue()))
                .andExpect(jsonPath("$.reputacao.quantidadeAvaliacoes").value(0));
    }

    @Test
    void deveRetornarNoDetalheSomenteReputacaoDeAvaliacoesVisiveis()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel avaliador = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);

        salvarAvaliacaoTeste(avaliador, doador, 5, true);
        salvarAvaliacaoTeste(avaliador, doador, 3, true);
        salvarAvaliacaoTeste(avaliador, doador, 1, false);

        mockMvc.perform(get("/api/doacoes/{id}", doacao.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reputacao.media").value(4.0))
                .andExpect(jsonPath("$.reputacao.quantidadeAvaliacoes").value(2));
    }

    @Test
    void naoDeveIncluirReputacaoNaListaPublicaDeDoacoes() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel avaliador = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        String termo = "reputacao-" + UUID.randomUUID();
        doacao.setTitulo("Doação " + termo);
        doacaoRepository.saveAndFlush(doacao);
        salvarAvaliacaoTeste(avaliador, doador, 4, true);

        mockMvc.perform(get("/api/doacoes")
                        .param("termo", termo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(doacao.getId()))
                .andExpect(jsonPath("$.content[0].reputacao").doesNotExist());
    }

    @Test
    void devePesquisarTermoNoTituloOuDescricaoSemDiferenciarMaiusculas()
            throws Exception {
        String termo = "mesa-" + UUID.randomUUID();
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        DoacaoModel noTitulo = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        noTitulo.setTitulo("Doação de " + termo);
        doacaoRepository.saveAndFlush(noTitulo);

        DoacaoModel naDescricao = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        naDescricao.setDescricao(
                "Mesa em bom estado. Referência: " + termo);
        doacaoRepository.saveAndFlush(naDescricao);

        criarDoacaoTeste(doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(get("/api/doacoes")
                        .param("termo", termo.toUpperCase(Locale.ROOT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void deveCombinarTermoComFiltrosDeCategoriaELocalizacao() throws Exception {
        String termo = "armario-" + UUID.randomUUID();
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        DoacaoModel correspondente = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        correspondente.setTitulo("Doação: " + termo);
        correspondente.setCategoria(CategoriaDoacao.MOVEIS);
        correspondente.setEstado("SC");
        correspondente.setCidade("Blumenau");
        correspondente.setBairro("Vila Nova");
        doacaoRepository.saveAndFlush(correspondente);

        DoacaoModel categoriaDiferente = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        categoriaDiferente.setTitulo("Doação: " + termo);
        categoriaDiferente.setCategoria(CategoriaDoacao.ALIMENTOS);
        categoriaDiferente.setEstado("SC");
        categoriaDiferente.setCidade("Blumenau");
        categoriaDiferente.setBairro("Vila Nova");
        doacaoRepository.saveAndFlush(categoriaDiferente);

        DoacaoModel estadoDiferente = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        estadoDiferente.setTitulo("Doação: " + termo);
        estadoDiferente.setCategoria(CategoriaDoacao.MOVEIS);
        estadoDiferente.setEstado("RS");
        estadoDiferente.setCidade("Blumenau");
        estadoDiferente.setBairro("Vila Nova");
        doacaoRepository.saveAndFlush(estadoDiferente);

        DoacaoModel cidadeDiferente = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        cidadeDiferente.setTitulo("Doação: " + termo);
        cidadeDiferente.setCategoria(CategoriaDoacao.MOVEIS);
        cidadeDiferente.setEstado("SC");
        cidadeDiferente.setCidade("Joinville");
        cidadeDiferente.setBairro("Vila Nova");
        doacaoRepository.saveAndFlush(cidadeDiferente);

        DoacaoModel bairroDiferente = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        bairroDiferente.setTitulo("Doação: " + termo);
        bairroDiferente.setCategoria(CategoriaDoacao.MOVEIS);
        bairroDiferente.setEstado("SC");
        bairroDiferente.setCidade("Blumenau");
        bairroDiferente.setBairro("Centro");
        doacaoRepository.saveAndFlush(bairroDiferente);

        DoacaoModel indisponivel = criarDoacaoTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        indisponivel.setTitulo("Doação: " + termo);
        indisponivel.setCategoria(CategoriaDoacao.MOVEIS);
        indisponivel.setEstado("SC");
        indisponivel.setCidade("Blumenau");
        indisponivel.setBairro("Vila Nova");
        doacaoRepository.saveAndFlush(indisponivel);

        mockMvc.perform(get("/api/doacoes")
                        .param("termo", termo.toUpperCase(Locale.ROOT))
                        .param("categoria", "MOVEIS")
                        .param("estado", "sc")
                        .param("cidade", "blumenau")
                        .param("bairro", "vila nova"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(correspondente.getId()))
                .andExpect(jsonPath("$.content[0].categoria").value("MOVEIS"))
                .andExpect(jsonPath("$.content[0].estado").value("SC"))
                .andExpect(jsonPath("$.content[0].cidade").value("Blumenau"))
                .andExpect(jsonPath("$.content[0].bairro").value("Vila Nova"));
    }

    @Test
    void deveCombinarTermoComCategoriaSemExigirFiltrosDeLocalizacao()
            throws Exception {
        String termo = "mesa-" + UUID.randomUUID();
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        DoacaoModel movelBlumenau = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        movelBlumenau.setTitulo("Mesa de madeira " + termo);
        movelBlumenau.setCategoria(CategoriaDoacao.MOVEIS);
        movelBlumenau.setEstado("SC");
        movelBlumenau.setCidade("Blumenau");
        doacaoRepository.saveAndFlush(movelBlumenau);

        DoacaoModel movelPortoAlegre = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        movelPortoAlegre.setDescricao("Mesa usada " + termo);
        movelPortoAlegre.setCategoria(CategoriaDoacao.MOVEIS);
        movelPortoAlegre.setEstado("RS");
        movelPortoAlegre.setCidade("Porto Alegre");
        doacaoRepository.saveAndFlush(movelPortoAlegre);

        DoacaoModel outraCategoria = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        outraCategoria.setTitulo("Mesa para doação " + termo);
        outraCategoria.setCategoria(CategoriaDoacao.OUTROS);
        outraCategoria.setEstado("SC");
        outraCategoria.setCidade("Joinville");
        doacaoRepository.saveAndFlush(outraCategoria);

        mockMvc.perform(get("/api/doacoes")
                        .param("termo", termo)
                        .param("categoria", "MOVEIS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    // Confirma que o tamanho solicitado não ultrapassa o máximo de 12 resultados.
    @Test
    void deveLimitarPaginaDeDoacoesA12Resultados() throws Exception {
        long disponiveisAntes = contarDoacoesDisponiveis();
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        for (int i = 0; i < 13; i++) {
            criarDoacaoTeste(doador, StatusDoacao.DISPONIVEL);
        }

        mockMvc.perform(get("/api/doacoes").param("tamanho", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(12))
                .andExpect(jsonPath("$.numberOfElements").value(12))
                .andExpect(jsonPath("$.totalElements").value(disponiveisAntes + 13));
    }

    // Confirma que visitantes podem consultar os detalhes de uma doação disponível.
    @Test
    void deveConsultarDetalhesPublicosDeDoacaoDisponivel() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoTeste(doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(get("/api/doacoes/{id}", doacao.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(doacao.getId()))
                .andExpect(jsonPath("$.titulo").value("Doação de teste"))
                .andExpect(jsonPath("$.nomeDoador").value("Usuário de teste"))
                .andExpect(jsonPath("$.status").value("DISPONIVEL"))
                .andExpect(jsonPath("$.documento").doesNotExist())
                .andExpect(jsonPath("$.telefone").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    // Confirma que os detalhes de uma doação indisponível não são públicos.
    @Test
    void deveRetornar404ParaDoacaoIndisponivel() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoTeste(doador, StatusDoacao.EM_NEGOCIACAO);

        mockMvc.perform(get("/api/doacoes/{id}", doacao.getId()))
                .andExpect(status().isNotFound());
    }

    // Confirma que uma doação inexistente retorna 404.
    @Test
    void deveRetornar404ParaDoacaoInexistente() throws Exception {
        mockMvc.perform(get("/api/doacoes/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveManifestarInteresseEmDoacaoDisponivel() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        InteresseModel interesse = interesseService.manifestar(
                doacao.getId(), instituicao.getId());

        assertNotNull(interesse.getId());
        assertEquals(StatusInteresse.PENDENTE, interesse.getStatus());
        assertNotNull(interesse.getManifestadoEm());
        assertEquals(doacao.getId(), interesse.getDoacao().getId());
        assertEquals(instituicao.getId(), interesse.getInstituicao().getId());
    }

    @Test
    void deveRejeitarSegundoInteresseAtivoDaMesmaInstituicaoNaDoacao() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        interesseService.manifestar(doacao.getId(), instituicao.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.manifestar(
                        doacao.getId(), instituicao.getId()));

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
    }

    @Test
    void deveReativarMesmoInteresseQuandoAnteriorFoiCancelado() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel anterior = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.CANCELADO);
        LocalDateTime dataAnterior = LocalDateTime.of(2020, 1, 1, 0, 0);
        anterior.setManifestadoEm(dataAnterior);
        interesseRepository.saveAndFlush(anterior);

        InteresseModel reativado = interesseService.manifestar(
                doacao.getId(), instituicao.getId());
        interesseRepository.flush();

        InteresseModel persistido = interesseRepository
                .findByDoacao_IdAndInstituicao_Id(
                        doacao.getId(), instituicao.getId())
                .orElseThrow();

        assertEquals(anterior.getId(), reativado.getId());
        assertEquals(anterior.getId(), persistido.getId());
        assertEquals(StatusInteresse.PENDENTE, persistido.getStatus());
        assertTrue(persistido.getManifestadoEm().isAfter(dataAnterior));
    }

    @Test
    void deveImpedirDuplicidadeDoParNoBancoMesmoComStatusDiferente() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        criarInteresseTeste(doacao, instituicao, StatusInteresse.PENDENTE);

        InteresseModel duplicado = new InteresseModel();
        duplicado.setDoacao(doacao);
        duplicado.setInstituicao(instituicao);
        duplicado.setStatus(StatusInteresse.CANCELADO);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> interesseRepository.saveAndFlush(duplicado));
    }

    @Test
    void devePermitirMesmaInstituicaoEmDoacoesDiferentes() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel primeiraDoacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        DoacaoModel segundaDoacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        InteresseModel primeiroInteresse = interesseService.manifestar(
                primeiraDoacao.getId(), instituicao.getId());
        InteresseModel segundoInteresse = interesseService.manifestar(
                segundaDoacao.getId(), instituicao.getId());

        assertEquals(StatusInteresse.PENDENTE, primeiroInteresse.getStatus());
        assertEquals(StatusInteresse.PENDENTE, segundoInteresse.getStatus());
        assertEquals(primeiraDoacao.getId(), primeiroInteresse.getDoacao().getId());
        assertEquals(segundaDoacao.getId(), segundoInteresse.getDoacao().getId());
    }

    @Test
    void devePermitirInstituicoesDiferentesNaMesmaDoacao() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel primeiraInstituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel segundaInstituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        InteresseModel primeiroInteresse = interesseService.manifestar(
                doacao.getId(), primeiraInstituicao.getId());
        InteresseModel segundoInteresse = interesseService.manifestar(
                doacao.getId(), segundaInstituicao.getId());

        assertEquals(StatusInteresse.PENDENTE, primeiroInteresse.getStatus());
        assertEquals(StatusInteresse.PENDENTE, segundoInteresse.getStatus());
        assertEquals(doacao.getId(), primeiroInteresse.getDoacao().getId());
        assertEquals(doacao.getId(), segundoInteresse.getDoacao().getId());
    }

    @Test
    void deveRejeitarInteresseEmDoacaoIndisponivel() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.manifestar(
                        doacao.getId(), instituicao.getId()));

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
    }

    @Test
    void deveRejeitarInteresseEmDoacaoInexistente() {
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.manifestar(Long.MAX_VALUE, instituicao.getId()));

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
    }

    @Test
    void deveRejeitarInteresseDeUsuarioQueNaoSejaInstituicao() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel usuarioDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.manifestar(
                        doacao.getId(), usuarioDoador.getId()));

        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
    }

    @Test
    void deveRejeitarInteresseDeInstituicaoInativa() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        instituicao.setSituacao(SituacaoUsuario.INATIVA);
        usuarioRepository.saveAndFlush(instituicao);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.manifestar(
                        doacao.getId(), instituicao.getId()));

        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
    }

    @Test
    void deveRejeitarInteresseDeInstituicaoInexistente() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.manifestar(
                        doacao.getId(), Long.MAX_VALUE));

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
    }

    @Test
    void deveRejeitarDoacaoFinalizadaMesmoComInteresseAnteriorNaoSelecionado() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.FINALIZADA);
        criarInteresseTeste(doacao, instituicao, StatusInteresse.NAO_SELECIONADO);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.manifestar(
                        doacao.getId(), instituicao.getId()));

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
    }

    @Test
    void deveCancelarProprioInteressePendente() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.PENDENTE);

        InteresseModel cancelado = interesseService.cancelar(
                interesse.getId(), instituicao.getId());

        assertEquals(StatusInteresse.CANCELADO, cancelado.getStatus());
        assertEquals(
                StatusInteresse.CANCELADO,
                interesseRepository.findById(interesse.getId())
                        .orElseThrow()
                        .getStatus());
    }

    @Test
    void deveImpedirInstituicaoDeCancelarInteresseDeOutra() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel proprietaria = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel solicitante = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, proprietaria, StatusInteresse.PENDENTE);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.cancelar(
                        interesse.getId(), solicitante.getId()));

        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
    }

    @Test
    void deveImpedirCancelamentoDeInteresseSelecionado() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.cancelar(
                        interesse.getId(), instituicao.getId()));

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
    }

    @Test
    void deveImpedirCancelamentoDeInteresseJaCancelado() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.CANCELADO);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.cancelar(
                        interesse.getId(), instituicao.getId()));

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
    }

    @Test
    void deveSelecionarInteresseEIniciarNegociacao() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicaoSelecionada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel outraInstituicao =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesseEscolhido = criarInteresseTeste(
                doacao, instituicaoSelecionada, StatusInteresse.PENDENTE);
        InteresseModel outroInteresse = criarInteresseTeste(
                doacao, outraInstituicao, StatusInteresse.PENDENTE);

        InteresseAcaoResponseDTO selecionado = interesseService.selecionar(
                doacao.getId(), interesseEscolhido.getId(), doador.getId());

        assertEquals(StatusInteresse.SELECIONADO, selecionado.status());
        assertEquals(
                instituicaoSelecionada.getNome(),
                selecionado.razaoSocial());
        assertEquals(StatusDoacao.EM_NEGOCIACAO, doacao.getStatus());
        assertEquals(
                StatusInteresse.PENDENTE,
                interesseRepository.findById(outroInteresse.getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                StatusInteresse.SELECIONADO,
                interesseRepository.findById(interesseEscolhido.getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                StatusDoacao.EM_NEGOCIACAO,
                doacaoRepository.findById(doacao.getId())
                        .orElseThrow()
                        .getStatus());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void deveSelecionarInteressePelaApi() throws Exception {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        SelecaoApiFixture fixture = transaction.execute(status -> {
            UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
            UsuarioModel instituicaoSelecionada =
                    criarUsuarioTeste(TipoPerfil.INSTITUICAO);
            UsuarioModel outraInstituicao =
                    criarUsuarioTeste(TipoPerfil.INSTITUICAO);
            DoacaoModel doacao = criarDoacaoInteresseTeste(
                    doador, StatusDoacao.DISPONIVEL);
            InteresseModel interesseEscolhido = criarInteresseTeste(
                    doacao, instituicaoSelecionada, StatusInteresse.PENDENTE);
            InteresseModel outroInteresse = criarInteresseTeste(
                    doacao, outraInstituicao, StatusInteresse.PENDENTE);

            return new SelecaoApiFixture(
                    doacao.getId(),
                    interesseEscolhido.getId(),
                    outroInteresse.getId(),
                    doador.getId(),
                    instituicaoSelecionada.getId(),
                    outraInstituicao.getId(),
                    instituicaoSelecionada.getNome(),
                    gerarToken(doador));
        });
        assertNotNull(fixture);

        try {
            mockMvc.perform(patch(
                            "/api/doacoes/{doacaoId}/interesses/{interesseId}/selecao",
                            fixture.doacaoId(), fixture.interesseEscolhidoId())
                            .header("Authorization", "Bearer " + fixture.token()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.interesseId")
                            .value(fixture.interesseEscolhidoId()))
                    .andExpect(jsonPath("$.razaoSocial")
                            .value(fixture.instituicaoNome()))
                    .andExpect(jsonPath("$.status").value("SELECIONADO"))
                    .andExpect(jsonPath("$.reputacao").doesNotExist())
                    .andExpect(jsonPath("$.telefone").doesNotExist())
                    .andExpect(jsonPath("$.email").doesNotExist())
                    .andExpect(jsonPath("$.documento").doesNotExist());

            transaction.executeWithoutResult(status -> {
                assertEquals(
                        StatusDoacao.EM_NEGOCIACAO,
                        doacaoRepository.findById(fixture.doacaoId())
                                .orElseThrow()
                                .getStatus());
                assertEquals(
                        StatusInteresse.SELECIONADO,
                        interesseRepository.findById(fixture.interesseEscolhidoId())
                                .orElseThrow()
                                .getStatus());
                assertEquals(
                        StatusInteresse.PENDENTE,
                        interesseRepository.findById(fixture.outroInteresseId())
                                .orElseThrow()
                                .getStatus());
            });
        } finally {
            transaction.executeWithoutResult(status -> {
                interesseRepository.deleteAllById(List.of(
                        fixture.interesseEscolhidoId(),
                        fixture.outroInteresseId()));
                doacaoRepository.deleteById(fixture.doacaoId());
                usuarioRepository.deleteAllById(List.of(
                        fixture.doadorId(),
                        fixture.instituicaoSelecionadaId(),
                        fixture.outraInstituicaoId()));
            });
        }
    }

    @Test
    void deveExigirAutenticacaoParaSelecionarInteressePelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.PENDENTE);

        mockMvc.perform(patch(
                        "/api/doacoes/{doacaoId}/interesses/{interesseId}/selecao",
                        doacao.getId(), interesse.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveImpedirOutroDoadorDeSelecionarInteressePelaApi() throws Exception {
        UsuarioModel doadorProprietario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doadorProprietario, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.PENDENTE);

        mockMvc.perform(patch(
                        "/api/doacoes/{doacaoId}/interesses/{interesseId}/selecao",
                        doacao.getId(), interesse.getId())
                        .header("Authorization", "Bearer " + gerarToken(outroDoador)))
                .andExpect(status().isForbidden());

        assertEquals(
                StatusDoacao.DISPONIVEL,
                doacaoRepository.findById(doacao.getId())
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                StatusInteresse.PENDENTE,
                interesseRepository.findById(interesse.getId())
                        .orElseThrow()
                        .getStatus());
    }

    @Test
    void deveRejeitarSelecaoPelaApiDeInteresseNaoPendente() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.CANCELADO);

        mockMvc.perform(patch(
                        "/api/doacoes/{doacaoId}/interesses/{interesseId}/selecao",
                        doacao.getId(), interesse.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveImpedirOutroDoadorDeSelecionarInteresse() {
        UsuarioModel doadorProprietario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doadorProprietario, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.PENDENTE);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.selecionar(
                        doacao.getId(), interesse.getId(), outroDoador.getId()));

        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
        assertEquals(StatusDoacao.DISPONIVEL, doacao.getStatus());
        assertEquals(StatusInteresse.PENDENTE, interesse.getStatus());
    }

    @Test
    void deveRejeitarSelecaoDeInteressePertencenteAOutraDoacao() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        DoacaoModel outraDoacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                outraDoacao, instituicao, StatusInteresse.PENDENTE);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.selecionar(
                        doacao.getId(), interesse.getId(), doador.getId()));

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals(StatusDoacao.DISPONIVEL, doacao.getStatus());
        assertEquals(StatusInteresse.PENDENTE, interesse.getStatus());
    }

    @Test
    void deveRejeitarSelecaoDeInteresseQueNaoEstaPendente() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.CANCELADO);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.selecionar(
                        doacao.getId(), interesse.getId(), doador.getId()));

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        assertEquals(StatusDoacao.DISPONIVEL, doacao.getStatus());
        assertEquals(StatusInteresse.CANCELADO, interesse.getStatus());
    }

    @Test
    void deveRejeitarSelecaoQuandoDoacaoNaoEstaDisponivel() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.PENDENTE);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.selecionar(
                        doacao.getId(), interesse.getId(), doador.getId()));

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals(StatusDoacao.EM_NEGOCIACAO, doacao.getStatus());
        assertEquals(StatusInteresse.PENDENTE, interesse.getStatus());
    }

    @Test
    void deveRejeitarSelecaoDeInteresseInexistente() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.selecionar(
                        doacao.getId(), Long.MAX_VALUE, doador.getId()));

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals(StatusDoacao.DISPONIVEL, doacao.getStatus());
    }

    @Test
    void deveOrdenarDoacoesPorDataDeCriacao() throws Exception {
        String termo = "ordenacao-" + UUID.randomUUID();
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel maisAntiga = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        maisAntiga.setTitulo("Doação antiga " + termo);
        doacaoRepository.saveAndFlush(maisAntiga);

        Thread.sleep(1100);

        DoacaoModel maisRecente = criarDoacaoTeste(
                doador, StatusDoacao.DISPONIVEL);
        maisRecente.setTitulo("Doação recente " + termo);
        doacaoRepository.saveAndFlush(maisRecente);

        mockMvc.perform(get("/api/doacoes")
                        .param("termo", termo)
                        .param("ordenacao", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(maisAntiga.getId()));
        mockMvc.perform(get("/api/doacoes")
                        .param("termo", termo)
                        .param("ordenacao", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(maisRecente.getId()));
    }

    @Test
    void deveListarSomenteInteressesAtivosParaDoadorProprietario() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicaoPendente =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel instituicaoSelecionada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel instituicaoCancelada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        criarInteresseTeste(
                doacao, instituicaoPendente, StatusInteresse.PENDENTE);
        criarInteresseTeste(
                doacao, instituicaoSelecionada, StatusInteresse.SELECIONADO);
        criarInteresseTeste(
                doacao, instituicaoCancelada, StatusInteresse.CANCELADO);
        var interessados = interesseService.listarInteressados(
                doacao.getId(), doador.getId());
        assertEquals(2, interessados.size());
        assertTrue(interessados.stream().anyMatch(
                item -> item.razaoSocial().equals(instituicaoPendente.getNome())
                        && item.status() == StatusInteresse.PENDENTE));
        assertTrue(interessados.stream().anyMatch(
                item -> item.razaoSocial().equals(instituicaoSelecionada.getNome())
                        && item.status() == StatusInteresse.SELECIONADO));
    }

    @Test
    void deveManifestarInteressePelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(post("/api/doacoes/{id}/interesses", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(instituicao)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.interesseId").exists())
                .andExpect(jsonPath("$.razaoSocial").value(instituicao.getNome()))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.manifestadoEm").exists())
                .andExpect(jsonPath("$.reputacao").doesNotExist())
                .andExpect(jsonPath("$.documento").doesNotExist())
                .andExpect(jsonPath("$.telefone").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void deveExigirAutenticacaoParaManifestarInteressePelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(post("/api/doacoes/{id}/interesses", doacao.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarDoadorAoManifestarInteressePelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel usuarioDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(post("/api/doacoes/{id}/interesses", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(usuarioDoador)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveRejeitarInstituicaoInativaAoManifestarInteressePelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        instituicao.setSituacao(SituacaoUsuario.INATIVA);
        usuarioRepository.saveAndFlush(instituicao);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(post("/api/doacoes/{id}/interesses", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(instituicao)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarInteressePelaApiQuandoDoacaoEstiverIndisponivel() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);

        mockMvc.perform(post("/api/doacoes/{id}/interesses", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(instituicao)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveRejeitarInteresseDuplicadoPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        criarInteresseTeste(doacao, instituicao, StatusInteresse.PENDENTE);

        mockMvc.perform(post("/api/doacoes/{id}/interesses", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(instituicao)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveCancelarInteressePendentePelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.PENDENTE);

        mockMvc.perform(patch(
                        "/api/interesses/{interesseId}/cancelamento",
                        interesse.getId())
                        .header("Authorization", "Bearer " + gerarToken(instituicao)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interesseId").value(interesse.getId()))
                .andExpect(jsonPath("$.status").value("CANCELADO"))
                .andExpect(jsonPath("$.reputacao").doesNotExist())
                .andExpect(jsonPath("$.documento").doesNotExist())
                .andExpect(jsonPath("$.telefone").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void deveExigirAutenticacaoParaCancelarInteressePelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.PENDENTE);

        mockMvc.perform(patch(
                        "/api/interesses/{interesseId}/cancelamento",
                        interesse.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveImpedirInstituicaoDeCancelarInteresseDeOutraPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel proprietaria = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel solicitante = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, proprietaria, StatusInteresse.PENDENTE);

        mockMvc.perform(patch(
                        "/api/interesses/{interesseId}/cancelamento",
                        interesse.getId())
                        .header("Authorization", "Bearer " + gerarToken(solicitante)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveImpedirCancelamentoDeInteresseNaoPendentePelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(patch(
                        "/api/interesses/{interesseId}/cancelamento",
                        interesse.getId())
                        .header("Authorization", "Bearer " + gerarToken(instituicao)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRetornarInteressadosSemExporDadosPrivadosPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel interesse = criarInteresseTeste(
                doacao, instituicao, StatusInteresse.PENDENTE);

        mockMvc.perform(get("/api/doacoes/{id}/interesses", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].interesseId").value(interesse.getId()))
                .andExpect(jsonPath("$[0].razaoSocial").value(instituicao.getNome()))
                .andExpect(jsonPath("$[0].status").value("PENDENTE"))
                .andExpect(jsonPath("$[0].manifestadoEm").exists())
                .andExpect(jsonPath("$[0].reputacao.media").value(nullValue()))
                .andExpect(jsonPath("$[0].reputacao.quantidadeAvaliacoes").value(0))
                .andExpect(jsonPath("$[0].documento").doesNotExist())
                .andExpect(jsonPath("$[0].telefone").doesNotExist())
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void deveRetornarReputacaoPublicaDaInstituicaoInteressada() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel avaliador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        criarInteresseTeste(doacao, instituicao, StatusInteresse.PENDENTE);

        salvarAvaliacaoTeste(avaliador, instituicao, 5, true);
        salvarAvaliacaoTeste(avaliador, instituicao, 3, true);
        salvarAvaliacaoTeste(avaliador, instituicao, 1, false);

        mockMvc.perform(get("/api/doacoes/{id}/interesses", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reputacao.media").value(4.0))
                .andExpect(jsonPath("$[0].reputacao.quantidadeAvaliacoes").value(2));
    }

    @Test
    void deveExigirAutenticacaoParaListarInteressadosPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(get("/api/doacoes/{id}/interesses", doacao.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveImpedirOutroDoadorDeListarInteressadosPelaApi() throws Exception {
        UsuarioModel doadorProprietario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doadorProprietario, StatusDoacao.DISPONIVEL);

        mockMvc.perform(get("/api/doacoes/{id}/interesses", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(outroDoador)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveImpedirOutroDoadorDeConsultarInteressados() {
        UsuarioModel doadorProprietario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doadorProprietario, StatusDoacao.DISPONIVEL);
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.listarInteressados(
                        doacao.getId(), outroDoador.getId()));
        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
    }

    @Test
    void deveRetornar404AoListarInteressadosDeDoacaoInexistente() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interesseService.listarInteressados(
                        Long.MAX_VALUE, doador.getId()));
        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
    }

    @Test
    void deveRetornarContatoDaInstituicaoSelecionadaParaODoador() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        instituicao.setNome("Instituição selecionada");
        instituicao.setEmail("instituicao-selecionada@example.com");
        instituicao.setTelefone("48987654321");
        usuarioRepository.saveAndFlush(instituicao);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        criarInteresseTeste(doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(get("/api/doacoes/{id}/contato", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Instituição selecionada"))
                .andExpect(jsonPath("$.email").value("instituicao-selecionada@example.com"))
                .andExpect(jsonPath("$.telefone").value("48987654321"))
                .andExpect(jsonPath("$.documento").doesNotExist());
    }

    @Test
    void deveRetornarContatoDoDoadorParaInstituicaoSelecionada() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        doador.setNome("Doador proprietário");
        doador.setEmail("doador-proprietario@example.com");
        doador.setTelefone("47912345678");
        usuarioRepository.saveAndFlush(doador);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        criarInteresseTeste(doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(get("/api/doacoes/{id}/contato", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(instituicao)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Doador proprietário"))
                .andExpect(jsonPath("$.email").value("doador-proprietario@example.com"))
                .andExpect(jsonPath("$.telefone").value("47912345678"))
                .andExpect(jsonPath("$.documento").doesNotExist());
    }

    @Test
    void deveImpedirTerceiroDeConsultarContatoDaNegociacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicaoSelecionada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel terceiro = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        criarInteresseTeste(
                doacao, instituicaoSelecionada, StatusInteresse.SELECIONADO);

        mockMvc.perform(get("/api/doacoes/{id}/contato", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(terceiro)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveExigirAutenticacaoParaConsultarContato() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);

        mockMvc.perform(get("/api/doacoes/{id}/contato", doacao.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveEncerrarNegociacaoEPreservarInteressesPendentesPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicaoSelecionada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel instituicaoPendente =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        InteresseModel selecionado = criarInteresseTeste(
                doacao, instituicaoSelecionada, StatusInteresse.SELECIONADO);
        InteresseModel pendente = criarInteresseTeste(
                doacao, instituicaoPendente, StatusInteresse.PENDENTE);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/encerramento-negociacao", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(doacao.getId()))
                .andExpect(jsonPath("$.status").value("DISPONIVEL"));

        assertEquals(
                StatusInteresse.CANCELADO,
                interesseRepository.findById(selecionado.getId()).orElseThrow().getStatus());
        assertEquals(
                StatusInteresse.PENDENTE,
                interesseRepository.findById(pendente.getId()).orElseThrow().getStatus());
        assertEquals(
                StatusDoacao.DISPONIVEL,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getStatus());
    }

    @Test
    void deveImpedirOutroDoadorDeEncerrarNegociacaoPelaApi() throws Exception {
        UsuarioModel doadorProprietario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doadorProprietario, StatusDoacao.EM_NEGOCIACAO);
        criarInteresseTeste(doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/encerramento-negociacao", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(outroDoador)))
                .andExpect(status().isForbidden());

        assertEquals(
                StatusDoacao.EM_NEGOCIACAO,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getStatus());
    }

    @Test
    void deveRejeitarEncerramentoQuandoDoacaoNaoEstiverEmNegociacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/encerramento-negociacao", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveExigirAutenticacaoParaEncerrarNegociacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/encerramento-negociacao", doacao.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveFinalizarDoacaoEEncerrarInteressesPendentesPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicaoSelecionada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel instituicaoPendente =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        InteresseModel selecionado = criarInteresseTeste(
                doacao, instituicaoSelecionada, StatusInteresse.SELECIONADO);
        InteresseModel pendente = criarInteresseTeste(
                doacao, instituicaoPendente, StatusInteresse.PENDENTE);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/finalizacao", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(doacao.getId()))
                .andExpect(jsonPath("$.status").value("FINALIZADA"));

        assertEquals(
                StatusInteresse.SELECIONADO,
                interesseRepository.findById(selecionado.getId()).orElseThrow().getStatus());
        assertEquals(
                StatusInteresse.NAO_SELECIONADO,
                interesseRepository.findById(pendente.getId()).orElseThrow().getStatus());
        assertEquals(
                StatusDoacao.FINALIZADA,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getStatus());
    }

    @Test
    void deveImpedirOutroDoadorDeFinalizarDoacaoPelaApi() throws Exception {
        UsuarioModel doadorProprietario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doadorProprietario, StatusDoacao.EM_NEGOCIACAO);
        criarInteresseTeste(doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/finalizacao", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(outroDoador)))
                .andExpect(status().isForbidden());

        assertEquals(
                StatusDoacao.EM_NEGOCIACAO,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getStatus());
    }

    @Test
    void deveRejeitarFinalizacaoQuandoDoacaoNaoEstiverEmNegociacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/finalizacao", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveExigirAutenticacaoParaFinalizarDoacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/finalizacao", doacao.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveAtualizarParcialmenteDoacaoDisponivelPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        String tituloOriginal = doacao.getTitulo();
        String descricaoOriginal = doacao.getDescricao();

        mockMvc.perform(patch("/api/doacoes/{id}", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cidade": "Joinville",
                                  "estado": "sc"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cidade").value("Joinville"))
                .andExpect(jsonPath("$.estado").value("SC"))
                .andExpect(jsonPath("$.titulo").value(tituloOriginal))
                .andExpect(jsonPath("$.descricao").value(descricaoOriginal))
                .andExpect(jsonPath("$.status").value("DISPONIVEL"));

        DoacaoModel atualizada = doacaoRepository.findById(doacao.getId()).orElseThrow();
        assertEquals("Joinville", atualizada.getCidade());
        assertEquals("SC", atualizada.getEstado());
        assertEquals(tituloOriginal, atualizada.getTitulo());
        assertEquals(descricaoOriginal, atualizada.getDescricao());
    }

    @Test
    void deveImpedirOutroDoadorDeEditarDoacaoPelaApi() throws Exception {
        UsuarioModel proprietario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                proprietario, StatusDoacao.DISPONIVEL);
        String tituloOriginal = doacao.getTitulo();

        mockMvc.perform(patch("/api/doacoes/{id}", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(outroDoador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Novo título válido para doação"
                                }
                                """))
                .andExpect(status().isForbidden());

        assertEquals(
                tituloOriginal,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getTitulo());
    }

    @Test
    void deveRejeitarEdicaoQuandoDoacaoNaoEstiverDisponivel() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);

        mockMvc.perform(patch("/api/doacoes/{id}", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cidade": "Joinville"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRejeitarEdicaoSemCampos() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(patch("/api/doacoes/{id}", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRejeitarEdicaoComValorInvalidoAposNormalizacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        String tituloOriginal = doacao.getTitulo();

        mockMvc.perform(patch("/api/doacoes/{id}", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "     "
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(
                tituloOriginal,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getTitulo());
    }

    @Test
    void deveExigirAutenticacaoParaEditarDoacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(patch("/api/doacoes/{id}", doacao.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cidade": "Joinville"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveCancelarDoacaoDisponivelEPreservarHistoricoDeInteressesPelaApi()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicaoPendente =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel instituicaoCancelada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
        InteresseModel pendente = criarInteresseTeste(
                doacao, instituicaoPendente, StatusInteresse.PENDENTE);
        InteresseModel cancelado = criarInteresseTeste(
                doacao, instituicaoCancelada, StatusInteresse.CANCELADO);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/cancelamento", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(doacao.getId()))
                .andExpect(jsonPath("$.status").value("CANCELADA"));

        assertEquals(
                StatusInteresse.CANCELADO,
                interesseRepository.findById(pendente.getId()).orElseThrow().getStatus());
        assertEquals(
                StatusInteresse.CANCELADO,
                interesseRepository.findById(cancelado.getId()).orElseThrow().getStatus());
        assertEquals(
                StatusDoacao.CANCELADA,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getStatus());
    }

    @Test
    void deveCancelarDoacaoEmNegociacaoEInteressesAtivosPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicaoSelecionada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel instituicaoPendente =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        InteresseModel selecionado = criarInteresseTeste(
                doacao, instituicaoSelecionada, StatusInteresse.SELECIONADO);
        InteresseModel pendente = criarInteresseTeste(
                doacao, instituicaoPendente, StatusInteresse.PENDENTE);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/cancelamento", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));

        assertEquals(
                StatusInteresse.CANCELADO,
                interesseRepository.findById(selecionado.getId()).orElseThrow().getStatus());
        assertEquals(
                StatusInteresse.CANCELADO,
                interesseRepository.findById(pendente.getId()).orElseThrow().getStatus());
        assertEquals(
                StatusDoacao.CANCELADA,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getStatus());
    }

    @Test
    void deveImpedirOutroDoadorDeCancelarDoacaoPelaApi() throws Exception {
        UsuarioModel proprietario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                proprietario, StatusDoacao.DISPONIVEL);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/cancelamento", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(outroDoador)))
                .andExpect(status().isForbidden());

        assertEquals(
                StatusDoacao.DISPONIVEL,
                doacaoRepository.findById(doacao.getId()).orElseThrow().getStatus());
    }

    @Test
    void deveRejeitarCancelamentoDeDoacaoFinalizadaPelaApi() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.FINALIZADA);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/cancelamento", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveExigirAutenticacaoParaCancelarDoacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(patch(
                        "/api/doacoes/{id}/cancelamento", doacao.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveAtualizarTelefoneFormatadoENormalizarParaDigitos() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(patch("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "telefone": "(48) 99999-9999"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefone").value("48999999999"));

        assertEquals(
                "48999999999",
                usuarioRepository.findById(usuario.getId()).orElseThrow().getTelefone());
    }

    @Test
    void deveRejeitarTelefoneComQuantidadeDeDigitosInvalida() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(patch("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "telefone": "12345"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRejeitarTelefoneComCaracteresNaoPermitidos() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(patch("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "telefone": "48abc99999999"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveAtualizarPerfilParcialmenteEPreservarCamposOmitidos() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);
        String emailOriginal = usuario.getEmail();
        String telefoneOriginal = usuario.getTelefone();

        mockMvc.perform(patch("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Nome atualizado"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Nome atualizado"))
                .andExpect(jsonPath("$.email").value(emailOriginal))
                .andExpect(jsonPath("$.telefone").value(telefoneOriginal))
                .andExpect(jsonPath("$.documento").value(
                        "***.***.***-" + usuario.getDocumento().substring(9)))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());

        UsuarioModel atualizado = usuarioRepository.findById(usuario.getId()).orElseThrow();
        assertEquals("Nome atualizado", atualizado.getNome());
        assertEquals(emailOriginal, atualizado.getEmail());
        assertEquals(telefoneOriginal, atualizado.getTelefone());
    }

    @Test
    void deveNormalizarEmailAoAtualizarPerfil() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(patch("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "NOVO-EMAIL@example.com"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("novo-email@example.com"));
    }

    @Test
    void deveRejeitarEmailJaUtilizadoAoAtualizarPerfil() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroUsuario = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        mockMvc.perform(patch("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s"
                                }
                                """.formatted(outroUsuario.getEmail())))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRejeitarAtualizacaoDePerfilSemCampos() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(patch("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveExigirAutenticacaoParaAtualizarPerfil() throws Exception {
        mockMvc.perform(patch("/api/usuarios/meu-perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Nome atualizado"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRetornarMeuPerfilComDocumentoMascaradoESemSenha() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);
        String documentoMascarado =
                "***.***.***-" + usuario.getDocumento().substring(9);

        mockMvc.perform(get("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(usuario.getId()))
                .andExpect(jsonPath("$.nome").value(usuario.getNome()))
                .andExpect(jsonPath("$.documento").value(documentoMascarado))
                .andExpect(jsonPath("$.email").value(usuario.getEmail()))
                .andExpect(jsonPath("$.telefone").value(usuario.getTelefone()))
                .andExpect(jsonPath("$.tipoPerfil").value("DOADOR"))
                .andExpect(jsonPath("$.situacao").value("ATIVA"))
                .andExpect(jsonPath("$.reputacao.media").value(nullValue()))
                .andExpect(jsonPath("$.reputacao.quantidadeAvaliacoes").value(0))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void deveRetornarReputacaoAgregadaNoMeuPerfil() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel avaliador = criarUsuarioTeste(TipoPerfil.DOADOR);

        salvarAvaliacaoTeste(avaliador, usuario, 5, true);
        salvarAvaliacaoTeste(avaliador, usuario, 3, true);
        salvarAvaliacaoTeste(avaliador, usuario, 1, false);

        mockMvc.perform(get("/api/usuarios/meu-perfil")
                        .header("Authorization", "Bearer " + gerarToken(usuario)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reputacao.media").value(4.0))
                .andExpect(jsonPath("$.reputacao.quantidadeAvaliacoes").value(2));
    }

    @Test
    void deveExigirAutenticacaoParaConsultarMeuPerfil() throws Exception {
        mockMvc.perform(get("/api/usuarios/meu-perfil"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveAlterarSenhaEPermitirLoginApenasComANovaSenha() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);
        String senhaAtual = "SenhaAntiga1!";
        usuario.setSenhaHash(passwordEncoder.encode(senhaAtual));
        usuarioRepository.saveAndFlush(usuario);

        mockMvc.perform(patch("/api/usuarios/meu-perfil/alterar-senha")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "SenhaAntiga1!",
                                  "novaSenha": "SenhaNova2!",
                                  "confirmacaoNovaSenha": "SenhaNova2!"
                                }
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "senha": "SenhaNova2!"
                                }
                                """.formatted(usuario.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "senha": "SenhaAntiga1!"
                                }
                                """.formatted(usuario.getEmail())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarAlteracaoComSenhaAtualIncorreta() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);
        usuario.setSenhaHash(passwordEncoder.encode("SenhaCorreta1!"));
        usuarioRepository.saveAndFlush(usuario);

        mockMvc.perform(patch("/api/usuarios/meu-perfil/alterar-senha")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "SenhaErrada1!",
                                  "novaSenha": "SenhaNova2!",
                                  "confirmacaoNovaSenha": "SenhaNova2!"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRejeitarAlteracaoQuandoConfirmacaoDaSenhaDivergir() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);
        usuario.setSenhaHash(passwordEncoder.encode("SenhaAtual1!"));
        usuarioRepository.saveAndFlush(usuario);

        mockMvc.perform(patch("/api/usuarios/meu-perfil/alterar-senha")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "SenhaAtual1!",
                                  "novaSenha": "SenhaNova2!",
                                  "confirmacaoNovaSenha": "SenhaDiferente3!"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRejeitarNovaSenhaForaDaPolitica() throws Exception {
        UsuarioModel usuario = criarUsuarioTeste(TipoPerfil.DOADOR);
        usuario.setSenhaHash(passwordEncoder.encode("SenhaAtual1!"));
        usuarioRepository.saveAndFlush(usuario);

        mockMvc.perform(patch("/api/usuarios/meu-perfil/alterar-senha")
                        .header("Authorization", "Bearer " + gerarToken(usuario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "SenhaAtual1!",
                                  "novaSenha": "senhasemregras",
                                  "confirmacaoNovaSenha": "senhasemregras"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveExigirAutenticacaoParaAlterarSenha() throws Exception {
        mockMvc.perform(patch("/api/usuarios/meu-perfil/alterar-senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "SenhaAtual1!",
                                  "novaSenha": "SenhaNova2!",
                                  "confirmacaoNovaSenha": "SenhaNova2!"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void doadorPodeAvaliarInstituicaoAposFinalizacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.FINALIZADA);
        criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 5,
                                  "comentario": "Ótima experiência."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.doacaoId").value(doacao.getId()))
                .andExpect(jsonPath("$.nota").value(5))
                .andExpect(jsonPath("$.criadoEm").isNotEmpty())
                .andExpect(jsonPath("$.comentario").doesNotExist());
    }

    @Test
    void instituicaoPodeAvaliarDoadorAposFinalizacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.FINALIZADA);
        criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", doacao.getId())
                        .header(
                                "Authorization",
                                "Bearer " + gerarToken(instituicao))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 4,
                                  "comentario": "Doação recebida corretamente."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.doacaoId").value(doacao.getId()))
                .andExpect(jsonPath("$.nota").value(4))
                .andExpect(jsonPath("$.criadoEm").isNotEmpty())
                .andExpect(jsonPath("$.comentario").doesNotExist());
    }

    @Test
    void deveRejeitarAvaliacaoDeDoacaoNaoFinalizada() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.EM_NEGOCIACAO);
        criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 5
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void deveImpedirTerceiroDeAvaliarDoacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel terceiro = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.FINALIZADA);
        criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", doacao.getId())
                        .header(
                                "Authorization",
                                "Bearer " + gerarToken(terceiro))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 5
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveImpedirAvaliacaoDuplicadaNaMesmaDoacao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.FINALIZADA);
        criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 5
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 4
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRejeitarNotaForaDoIntervaloPermitido() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.FINALIZADA);
        criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);

        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 6
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRejeitarComentarioMaiorQueQuinhentosCaracteres() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.FINALIZADA);
        criarInteresseTeste(
                doacao, instituicao, StatusInteresse.SELECIONADO);
        String comentarioLongo = "a".repeat(501);

        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", doacao.getId())
                        .header("Authorization", "Bearer " + gerarToken(doador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 5,
                                  "comentario": "%s"
                                }
                                """.formatted(comentarioLongo)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveExigirAutenticacaoParaCriarAvaliacao() throws Exception {
        mockMvc.perform(post(
                        "/api/doacoes/{doacaoId}/avaliacoes", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nota": 5
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveCalcularReputacaoSomenteComAvaliacoesVisiveis() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        salvarAvaliacaoTeste(doador, instituicao, 5, true);
        salvarAvaliacaoTeste(doador, instituicao, 3, true);
        salvarAvaliacaoTeste(doador, instituicao, 1, false);

        Double media =
                avaliacaoRepository.calcularMediaPublicaPorAvaliadoId(
                    instituicao.getId()
                );
        long quantidade =
                avaliacaoRepository.countByAvaliado_IdAndVisivelTrue(
                    instituicao.getId()
                );

        assertEquals(4.0, media, 0.001);
        assertEquals(2, quantidade);
    }

    @Test
    void deveRetornarMediaNulaEContagemZeroSemAvaliacoesVisiveis() {
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        Double media =
                avaliacaoRepository.calcularMediaPublicaPorAvaliadoId(
                    instituicao.getId()
                );
        long quantidade =
                avaliacaoRepository.countByAvaliado_IdAndVisivelTrue(
                    instituicao.getId()
                );

        assertNull(media);
        assertEquals(0, quantidade);
    }

    @Test
    void deveRetornarReputacoesCorretasParaMultiplasInstituicoesInteressadas() {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel avaliador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicaoAvaliada =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel instituicaoSemAvaliacoes =
                criarUsuarioTeste(TipoPerfil.INSTITUICAO);
    
        DoacaoModel doacao = criarDoacaoInteresseTeste(
                doador, StatusDoacao.DISPONIVEL);
    
        InteresseModel interesseAvaliado = criarInteresseTeste(
                doacao, instituicaoAvaliada, StatusInteresse.PENDENTE);
        InteresseModel interesseSemAvaliacoes = criarInteresseTeste(
                doacao, instituicaoSemAvaliacoes, StatusInteresse.PENDENTE);
    
        salvarAvaliacaoTeste(avaliador, instituicaoAvaliada, 5, true);
        salvarAvaliacaoTeste(avaliador, instituicaoAvaliada, 3, true);
    
        var resultados = interesseService.listarInteressados(
                doacao.getId(), doador.getId());
    
        var resultadoAvaliado = resultados.stream()
                .filter(item -> item.interesseId().equals(interesseAvaliado.getId()))
                .findFirst()
                .orElseThrow();
    
        var resultadoSemAvaliacoes = resultados.stream()
                .filter(item -> item.interesseId().equals(interesseSemAvaliacoes.getId()))
                .findFirst()
                .orElseThrow();
    
        assertEquals(4.0, resultadoAvaliado.reputacao().media(), 0.001);
        assertEquals(2L, resultadoAvaliado.reputacao().quantidadeAvaliacoes());
    
        assertNull(resultadoSemAvaliacoes.reputacao().media());
        assertEquals(0L, resultadoSemAvaliacoes.reputacao().quantidadeAvaliacoes());
    }

    @Test
    void deveListarSomenteDoacoesDoDoadorAutenticado() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel outroDoador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacaoDoDoador = criarDoacaoTeste(
            doador,
            StatusDoacao.DISPONIVEL
        );
        criarDoacaoTeste(outroDoador, StatusDoacao.DISPONIVEL);
        mockMvc.perform(get("/api/doacoes/minhas")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(doacaoDoDoador.getId()))
            .andExpect(jsonPath("$.content[0].status").value("DISPONIVEL"))
            .andExpect(jsonPath("$.content[0].instituicaoSelecionada").value(nullValue()))
            .andExpect(jsonPath("$.content[0].quantidadeInteressesPendentes").value(0))
            .andExpect(jsonPath("$.content[0].podeAvaliar").value(false));
    }

    @Test
    void deveExigirAutenticacaoParaConsultarMinhaVisaoGeral() throws Exception {
        mockMvc.perform(get("/api/usuarios/meu-resumo"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRetornarZerosNaVisaoGeralSemDados() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        mockMvc.perform(get("/api/usuarios/meu-resumo")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tipoPerfil").value("DOADOR"))
            .andExpect(jsonPath("$.totalDoacoesPublicadas").value(0))
            .andExpect(jsonPath("$.totalDoacoesFinalizadas").value(0))
            .andExpect(jsonPath("$.totalInteressesManifestados").value(0))
            .andExpect(jsonPath("$.totalInteressesSelecionados").value(0))
            .andExpect(jsonPath("$.mediaReputacao").value(0))
            .andExpect(jsonPath("$.quantidadeAvaliacoes").value(0));

        mockMvc.perform(get("/api/usuarios/meu-resumo")
                .header("Authorization", "Bearer " + gerarToken(instituicao)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tipoPerfil").value("INSTITUICAO"))
            .andExpect(jsonPath("$.totalDoacoesPublicadas").value(0))
            .andExpect(jsonPath("$.totalDoacoesFinalizadas").value(0))
            .andExpect(jsonPath("$.totalInteressesManifestados").value(0))
            .andExpect(jsonPath("$.totalInteressesSelecionados").value(0))
            .andExpect(jsonPath("$.mediaReputacao").value(0))
            .andExpect(jsonPath("$.quantidadeAvaliacoes").value(0));
    }

    @Test
    void deveCalcularVisaoGeralDoDoadorExcluindoDoacoesCanceladasEReputacaoOculta()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel primeiraInstituicao =
            criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel segundaInstituicao =
            criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        criarDoacaoTeste(doador, StatusDoacao.DISPONIVEL);
        criarDoacaoTeste(doador, StatusDoacao.EM_NEGOCIACAO);
        DoacaoModel finalizada =
            criarDoacaoTeste(doador, StatusDoacao.FINALIZADA);
        criarDoacaoTeste(doador, StatusDoacao.CANCELADA);
        criarAvaliacaoTeste(finalizada, primeiraInstituicao, doador, 4, true);
        criarAvaliacaoTeste(finalizada, segundaInstituicao, doador, 1, false);

        mockMvc.perform(get("/api/usuarios/meu-resumo")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalDoacoesPublicadas").value(3))
            .andExpect(jsonPath("$.totalDoacoesFinalizadas").value(1))
            .andExpect(jsonPath("$.totalInteressesManifestados").value(0))
            .andExpect(jsonPath("$.totalInteressesSelecionados").value(0))
            .andExpect(jsonPath("$.mediaReputacao").value(4.0))
            .andExpect(jsonPath("$.quantidadeAvaliacoes").value(1));
    }

    @Test
    void deveCalcularVisaoGeralDaInstituicaoContandoRelacoesUnicas()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel avaliador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        DoacaoModel emNegociacao =
            criarDoacaoTeste(doador, StatusDoacao.EM_NEGOCIACAO);
        DoacaoModel disponivel =
            criarDoacaoTeste(doador, StatusDoacao.DISPONIVEL);
        DoacaoModel cancelada =
            criarDoacaoTeste(doador, StatusDoacao.CANCELADA);
        DoacaoModel finalizada =
            criarDoacaoTeste(doador, StatusDoacao.FINALIZADA);

        criarInteresseTeste(
            emNegociacao, instituicao, StatusInteresse.SELECIONADO);
        criarInteresseTeste(
            disponivel, instituicao, StatusInteresse.PENDENTE);
        criarInteresseTeste(
            cancelada, instituicao, StatusInteresse.CANCELADO);
        criarAvaliacaoTeste(finalizada, avaliador, instituicao, 5, true);

        mockMvc.perform(get("/api/usuarios/meu-resumo")
                .header("Authorization", "Bearer " + gerarToken(instituicao)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalDoacoesPublicadas").value(0))
            .andExpect(jsonPath("$.totalDoacoesFinalizadas").value(0))
            .andExpect(jsonPath("$.totalInteressesManifestados").value(3))
            .andExpect(jsonPath("$.totalInteressesSelecionados").value(1))
            .andExpect(jsonPath("$.mediaReputacao").value(5.0))
            .andExpect(jsonPath("$.quantidadeAvaliacoes").value(1));
    }

    @Test
    void deveNegarVisaoGeralParaPerfilAdmin() throws Exception {
        UsuarioModel admin = criarUsuarioTeste(TipoPerfil.ADMIN);

        mockMvc.perform(get("/api/usuarios/meu-resumo")
                .header("Authorization", "Bearer " + gerarToken(admin)))
            .andExpect(status().isForbidden());
    }

    @Test
    void deveExigirAutenticacaoParaHistoricoDeDoacoes() throws Exception {
        mockMvc.perform(get("/api/doacoes/minhas"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveFiltrarHistoricoDoDoadorPorStatus() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        DoacaoModel finalizada = criarDoacaoTeste(
            doador,
            StatusDoacao.FINALIZADA
        );
        criarDoacaoTeste(doador, StatusDoacao.DISPONIVEL);

        mockMvc.perform(get("/api/doacoes/minhas")
                .param("status", "FINALIZADA")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(finalizada.getId()))
            .andExpect(jsonPath("$.content[0].status").value("FINALIZADA"));
    }

    @Test
    void deveNegarHistoricoDeDoacoesParaInstituicao() throws Exception {
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

        mockMvc.perform(get("/api/doacoes/minhas")
                .header("Authorization", "Bearer " + gerarToken(instituicao)))
            .andExpect(status().isForbidden());
    }

    @Test
    void devePaginarEOrdenarHistoricoDoDoador() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel primeira = criarDoacaoTeste(
            doador,
            StatusDoacao.DISPONIVEL
        );
        DoacaoModel segunda = criarDoacaoTeste(
            doador,
            StatusDoacao.CANCELADA
        );

        Long primeiraEsperada = primeira.getCriadoEm().isBefore(segunda.getCriadoEm())
            || (primeira.getCriadoEm().equals(segunda.getCriadoEm())
                && primeira.getId() < segunda.getId())
                    ? primeira.getId()
                    : segunda.getId();

        mockMvc.perform(get("/api/doacoes/minhas")
                .param("pagina", "0")
                .param("tamanho", "1")
                .param("ordenacao", "ASC")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.size").value(1))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].id").value(primeiraEsperada));

        mockMvc.perform(get("/api/doacoes/minhas")
                .param("pagina", "1")
                .param("tamanho", "1")
                .param("ordenacao", "ASC")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].id").value(
                primeiraEsperada.equals(primeira.getId())
                    ? segunda.getId()
                    : primeira.getId()
            ));
    }

    @Test
    void deveRetornarInstituicaoSelecionadaSemContarInteressesPendentes()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel avaliador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoTeste(
            doador,
            StatusDoacao.EM_NEGOCIACAO
        );

        criarInteresseTeste(doacao, instituicao, StatusInteresse.SELECIONADO);
        criarInteresseTeste(
            doacao,
            criarUsuarioTeste(TipoPerfil.INSTITUICAO),
            StatusInteresse.PENDENTE
        );
        criarInteresseTeste(
            doacao,
            criarUsuarioTeste(TipoPerfil.INSTITUICAO),
            StatusInteresse.PENDENTE
        );
        salvarAvaliacaoTeste(avaliador, instituicao, 5, true);
        salvarAvaliacaoTeste(avaliador, instituicao, 3, true);

        mockMvc.perform(get("/api/doacoes/minhas")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].instituicaoSelecionada.id")
                .value(instituicao.getId()))
            .andExpect(jsonPath("$.content[0].instituicaoSelecionada.nome")
                .value(instituicao.getNome()))
            .andExpect(jsonPath("$.content[0].instituicaoSelecionada.reputacao.media")
                .value(4.0))
            .andExpect(jsonPath("$.content[0].instituicaoSelecionada.reputacao.quantidadeAvaliacoes")
                .value(2))
            .andExpect(jsonPath("$.content[0].quantidadeInteressesPendentes")
                .value(nullValue()))
            .andExpect(jsonPath("$.content[0].podeAvaliar").value(false))
            .andExpect(jsonPath("$.content[0].email").doesNotExist())
            .andExpect(jsonPath("$.content[0].telefone").doesNotExist())
            .andExpect(jsonPath("$.content[0].documento").doesNotExist());
    }

    @Test
    void deveRetornarContagemDePendentesQuandoNaoHaInstituicaoSelecionada()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        DoacaoModel doacao = criarDoacaoTeste(
            doador,
            StatusDoacao.DISPONIVEL
        );

        criarInteresseTeste(
            doacao,
            criarUsuarioTeste(TipoPerfil.INSTITUICAO),
            StatusInteresse.PENDENTE
        );
        criarInteresseTeste(
            doacao,
            criarUsuarioTeste(TipoPerfil.INSTITUICAO),
            StatusInteresse.PENDENTE
        );

        mockMvc.perform(get("/api/doacoes/minhas")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].instituicaoSelecionada")
                .value(nullValue()))
            .andExpect(jsonPath("$.content[0].quantidadeInteressesPendentes")
                .value(2));
    }

    @Test
    void deveIndicarQuandoDoadorPodeAvaliarDoacaoFinalizada() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel outraInstituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel aindaNaoAvaliada = criarDoacaoTeste(
            doador,
            StatusDoacao.FINALIZADA
        );
        DoacaoModel jaAvaliada = criarDoacaoTeste(
            doador,
            StatusDoacao.FINALIZADA
        );
        DoacaoModel comMaisDeUmaInstituicaoSelecionada = criarDoacaoTeste(
            doador,
            StatusDoacao.FINALIZADA
        );

        criarInteresseTeste(
            aindaNaoAvaliada,
            instituicao,
            StatusInteresse.SELECIONADO
        );
        criarInteresseTeste(
            jaAvaliada,
            outraInstituicao,
            StatusInteresse.SELECIONADO
        );
        criarInteresseTeste(
            comMaisDeUmaInstituicaoSelecionada,
            criarUsuarioTeste(TipoPerfil.INSTITUICAO),
            StatusInteresse.SELECIONADO
        );
        criarInteresseTeste(
            comMaisDeUmaInstituicaoSelecionada,
            criarUsuarioTeste(TipoPerfil.INSTITUICAO),
            StatusInteresse.SELECIONADO
        );

        AvaliacaoModel avaliacao = new AvaliacaoModel();
        avaliacao.setDoacao(jaAvaliada);
        avaliacao.setAvaliador(doador);
        avaliacao.setAvaliado(outraInstituicao);
        avaliacao.setNota(5);
        avaliacaoRepository.saveAndFlush(avaliacao);

        mockMvc.perform(get("/api/doacoes/minhas")
                .param("ordenacao", "ASC")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].podeAvaliar").value(true))
            .andExpect(jsonPath("$.content[1].podeAvaliar").value(false))
            .andExpect(jsonPath("$.content[2].podeAvaliar").value(false));
    }

    @Test
    void deveRejeitarTamanhoAcimaDoLimiteNoHistoricoDoDoador() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(get("/api/doacoes/minhas")
                .param("tamanho", "13")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deveListarHistoricoDaInstituicaoComDadosDaDoacao()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel doacao = criarDoacaoTeste(
            doador,
            StatusDoacao.DISPONIVEL
        );
        InteresseModel interesse = criarInteresseTeste(
            doacao,
            instituicao,
            StatusInteresse.PENDENTE
        );

        mockMvc.perform(get("/api/interesses/meus")
                .header("Authorization", "Bearer " + gerarToken(instituicao)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].interesseId").value(interesse.getId()))
            .andExpect(jsonPath("$.content[0].doacaoId").value(doacao.getId()))
            .andExpect(jsonPath("$.content[0].titulo").value(doacao.getTitulo()))
            .andExpect(jsonPath("$.content[0].statusInteresse").value("PENDENTE"))
            .andExpect(jsonPath("$.content[0].statusDoacao").value("DISPONIVEL"))
            .andExpect(jsonPath("$.content[0].podeAvaliar").value(false))
            .andExpect(jsonPath("$.content[0].email").doesNotExist())
            .andExpect(jsonPath("$.content[0].telefone").doesNotExist())
            .andExpect(jsonPath("$.content[0].documento").doesNotExist());
    }

    @Test
    void deveExigirAutenticacaoParaHistoricoDeInteresses() throws Exception {
        mockMvc.perform(get("/api/interesses/meus"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void deveFiltrarHistoricoDaInstituicaoSomentePorStatusDoInteresse()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        UsuarioModel outraInstituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        DoacaoModel disponivel = criarDoacaoTeste(
            doador,
            StatusDoacao.DISPONIVEL
        );
        DoacaoModel finalizada = criarDoacaoTeste(
            doador,
            StatusDoacao.FINALIZADA
        );
        DoacaoModel cancelada = criarDoacaoTeste(
            doador,
            StatusDoacao.CANCELADA
        );
        InteresseModel esperado = criarInteresseTeste(
            finalizada,
            instituicao,
            StatusInteresse.SELECIONADO
        );
        InteresseModel selecionadoEmDoacaoDisponivel = criarInteresseTeste(
            disponivel,
            instituicao,
            StatusInteresse.SELECIONADO
        );
        criarInteresseTeste(
            disponivel,
            criarUsuarioTeste(TipoPerfil.INSTITUICAO),
            StatusInteresse.PENDENTE
        );
        criarInteresseTeste(
            cancelada,
            instituicao,
            StatusInteresse.CANCELADO
        );
        criarInteresseTeste(
            finalizada,
            outraInstituicao,
            StatusInteresse.SELECIONADO
        );

        mockMvc.perform(get("/api/interesses/meus")
                .param("statusInteresse", "SELECIONADO")
                .header("Authorization", "Bearer " + gerarToken(instituicao)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.content[0].statusInteresse").value("SELECIONADO"))
            .andExpect(jsonPath("$.content[1].statusInteresse").value("SELECIONADO"))
            .andExpect(jsonPath("$.content[*].interesseId")
                .value(org.hamcrest.Matchers.containsInAnyOrder(
                    esperado.getId().intValue(),
                    selecionadoEmDoacaoDisponivel.getId().intValue()
                )))
            .andExpect(jsonPath("$.content[*].statusDoacao")
                .value(org.hamcrest.Matchers.containsInAnyOrder(
                    "FINALIZADA",
                    "DISPONIVEL"
                )));
    }

    @Test
    void deveIndicarSeInstituicaoPodeAvaliarDoacaoFinalizada()
            throws Exception {
            UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
            UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
            DoacaoModel elegivel = criarDoacaoTeste(
                doador,
                StatusDoacao.FINALIZADA
        );
        DoacaoModel jaAvaliada = criarDoacaoTeste(
            doador,
            StatusDoacao.FINALIZADA
        );
        DoacaoModel comMaisDeUmaInstituicaoSelecionada = criarDoacaoTeste(
            doador,
            StatusDoacao.FINALIZADA
        );

        criarInteresseTeste(
            elegivel,
            instituicao,
            StatusInteresse.SELECIONADO
        );
        criarInteresseTeste(
            jaAvaliada,
            instituicao,
            StatusInteresse.SELECIONADO
        );
        criarInteresseTeste(
            comMaisDeUmaInstituicaoSelecionada,
            instituicao,
            StatusInteresse.SELECIONADO
        );
        criarInteresseTeste(
            comMaisDeUmaInstituicaoSelecionada,
            criarUsuarioTeste(TipoPerfil.INSTITUICAO),
            StatusInteresse.SELECIONADO
        );

        AvaliacaoModel avaliacao = new AvaliacaoModel();
        avaliacao.setDoacao(jaAvaliada);
        avaliacao.setAvaliador(instituicao);
        avaliacao.setAvaliado(doador);
        avaliacao.setNota(4);
        avaliacaoRepository.saveAndFlush(avaliacao);

        mockMvc.perform(get("/api/interesses/meus")
                .param("ordenacao", "ASC")
                .header("Authorization", "Bearer " + gerarToken(instituicao)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].podeAvaliar").value(true))
            .andExpect(jsonPath("$.content[1].podeAvaliar").value(false))
            .andExpect(jsonPath("$.content[2].podeAvaliar").value(false));
    }

    @Test
    void devePaginarEOrdenarHistoricoDaInstituicao() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);
        InteresseModel primeiro = criarInteresseTeste(
            criarDoacaoTeste(doador, StatusDoacao.DISPONIVEL),
            instituicao,
            StatusInteresse.PENDENTE
        );
        InteresseModel segundo = criarInteresseTeste(
            criarDoacaoTeste(doador, StatusDoacao.CANCELADA),
            instituicao,
            StatusInteresse.CANCELADO
        );

        Long primeiroEsperado =
            primeiro.getManifestadoEm().isBefore(segundo.getManifestadoEm())
                || (primeiro.getManifestadoEm().equals(segundo.getManifestadoEm())
                    && primeiro.getId() < segundo.getId())
                        ? primeiro.getId()
                        : segundo.getId();

        mockMvc.perform(get("/api/interesses/meus")
                .param("pagina", "0")
                .param("tamanho", "1")
                .param("ordenacao", "ASC")
                .header("Authorization", "Bearer " + gerarToken(instituicao)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.size").value(1))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].interesseId").value(primeiroEsperado));
    }

    @Test
    void deveNegarHistoricoDeInteressesParaDoador() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);

        mockMvc.perform(get("/api/interesses/meus")
                .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isForbidden());
    }

    @Test
    void deveBuscarDoacoesProximasPublicamente() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        String estado = estadoSemDoacoesTeste();
        String cidade = cidadeUnicaTeste();
        DoacaoModel atual = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        DoacaoModel proxima = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);

        mockMvc.perform(get("/api/doacoes/{id}/proximas", atual.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(proxima.getId()))
            .andExpect(jsonPath("$[0].titulo").value("Doação próxima de teste"))
            .andExpect(jsonPath("$[0].categoria").value("MOVEIS"))
            .andExpect(jsonPath("$[0].criadoEm").exists())
            .andExpect(jsonPath("$[0].bairro").value("Centro"))
            .andExpect(jsonPath("$[0].cidade").value(cidade))
            .andExpect(jsonPath("$[0].estado").value(estado))
            .andExpect(jsonPath("$[0].status").value("DISPONIVEL"));
    }

    @Test
    void deveRetornar404QuandoDoacaoBaseNaoExistir() throws Exception {
        mockMvc.perform(get("/api/doacoes/{id}/proximas", Long.MAX_VALUE))
            .andExpect(status().isNotFound());
    }

    @Test
    void naoDeveRetornarAPropriaDoacaoNasProximas() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        String estado = estadoSemDoacoesTeste();
        String cidade = cidadeUnicaTeste();
        DoacaoModel atual = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        DoacaoModel outra = criarDoacaoComLocalizacaoTeste(
            doador, "Itoupava", cidade, estado);

        mockMvc.perform(get("/api/doacoes/{id}/proximas", atual.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(outra.getId()));
    }

    @Test
    void deveOrdenarDoacoesProximasPorProximidade() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        String estado = estadoSemDoacoesTeste();
        String cidade = cidadeUnicaTeste();
        DoacaoModel atual = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        DoacaoModel mesmaCidade = criarDoacaoComLocalizacaoTeste(
            doador, "Itoupava", cidade, estado);
        DoacaoModel mesmoEstado = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", "Outra cidade", estado);
        DoacaoModel mesmoBairro = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);

        ajustarDataCriacaoTeste(mesmaCidade, LocalDateTime.of(2023, 1, 1, 0, 0));
        ajustarDataCriacaoTeste(mesmoEstado, LocalDateTime.of(2024, 1, 1, 0, 0));
        ajustarDataCriacaoTeste(mesmoBairro, LocalDateTime.of(2022, 1, 1, 0, 0));

        mockMvc.perform(get("/api/doacoes/{id}/proximas", atual.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].id").value(mesmoBairro.getId()))
            .andExpect(jsonPath("$[1].id").value(mesmaCidade.getId()))
            .andExpect(jsonPath("$[2].id").value(mesmoEstado.getId()));
    }

    @Test
    void deveLimitarTresDoacoesEOrdenarAsMaisRecentesPrimeiro() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        String estado = estadoSemDoacoesTeste();
        String cidade = cidadeUnicaTeste();
        DoacaoModel atual = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        DoacaoModel maisAntiga = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        DoacaoModel intermediaria = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        DoacaoModel recente = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        DoacaoModel maisRecente = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);

        ajustarDataCriacaoTeste(maisAntiga, LocalDateTime.of(2020, 1, 1, 0, 0));
        ajustarDataCriacaoTeste(intermediaria, LocalDateTime.of(2021, 1, 1, 0, 0));
        ajustarDataCriacaoTeste(recente, LocalDateTime.of(2022, 1, 1, 0, 0));
        ajustarDataCriacaoTeste(maisRecente, LocalDateTime.of(2023, 1, 1, 0, 0));

        mockMvc.perform(get("/api/doacoes/{id}/proximas", atual.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].id").value(maisRecente.getId()))
            .andExpect(jsonPath("$[1].id").value(recente.getId()))
            .andExpect(jsonPath("$[2].id").value(intermediaria.getId()));
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoHouverDoacoesNoMesmoEstado()
            throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        String estadoAtual = estadoSemDoacoesTeste();
        String cidade = cidadeUnicaTeste();
        DoacaoModel atual = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estadoAtual);
        String outroEstado = estadoSemDoacoesTeste();
        criarDoacaoComLocalizacaoTeste(
            doador, "Centro", "Outra cidade", outroEstado);

        mockMvc.perform(get("/api/doacoes/{id}/proximas", atual.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deveIgnorarDoacoesQueNaoEstejamDisponiveis() throws Exception {
        UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
        String estado = estadoSemDoacoesTeste();
        String cidade = cidadeUnicaTeste();
        DoacaoModel atual = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        DoacaoModel emNegociacao = criarDoacaoComLocalizacaoTeste(
            doador, "Centro", cidade, estado);
        emNegociacao.setStatus(StatusDoacao.EM_NEGOCIACAO);
        doacaoRepository.saveAndFlush(emNegociacao);

        mockMvc.perform(get("/api/doacoes/{id}/proximas", atual.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    private long contarDoacoesDisponiveis() {
        return doacaoRepository
                .findByStatus(StatusDoacao.DISPONIVEL, Pageable.unpaged())
                .getTotalElements();
    }

    private DoacaoModel criarDoacaoInteresseTeste(
            UsuarioModel doador,
            StatusDoacao status) {

        DoacaoModel doacao = new DoacaoModel();
        doacao.setDoador(doador);
        doacao.setTitulo("Doação para teste de interesse");
        doacao.setCategoria(CategoriaDoacao.MOVEIS);
        doacao.setDescricao("Item em bom estado disponível para doação.");
        doacao.setEstado("SC");
        doacao.setCidade("Blumenau");
        doacao.setBairro("Centro");
        doacao.setStatus(status);

        return doacaoRepository.saveAndFlush(doacao);
    }

    private DoacaoModel criarDoacaoComLocalizacaoTeste(
            UsuarioModel doador,
            String bairro,
            String cidade,
            String estado) {

        DoacaoModel doacao = new DoacaoModel();
        doacao.setDoador(doador);
        doacao.setTitulo("Doação próxima de teste");
        doacao.setCategoria(CategoriaDoacao.MOVEIS);
        doacao.setDescricao("Item em bom estado disponível para doação.");
        doacao.setEstado(estado);
        doacao.setCidade(cidade);
        doacao.setBairro(bairro);
        doacao.setStatus(StatusDoacao.DISPONIVEL);

        return doacaoRepository.saveAndFlush(doacao);
    }

    private String estadoSemDoacoesTeste() {
        List<String> estadosExistentes = doacaoRepository.findAll().stream()
            .map(DoacaoModel::getEstado)
            .toList();

        for (char letra = 'A'; letra <= 'Z'; letra++) {
            for (char digito = '0'; digito <= '9'; digito++) {
                String candidato = "" + letra + digito;
                if (!estadosExistentes.contains(candidato)) {
                    return candidato;
                }
            }
        }

        throw new IllegalStateException(
            "Não foi possível encontrar um estado isolado para o teste."
        );
    }

    private String cidadeUnicaTeste() {
        return "Cidade teste " + UUID.randomUUID();
    }

    private void ajustarDataCriacaoTeste(
            DoacaoModel doacao,
            LocalDateTime criadoEm) {

        jdbcTemplate.update(
            "UPDATE tb_doacoes SET criado_em = ? WHERE id = ?",
            criadoEm,
            doacao.getId()
        );
    }

    private InteresseModel criarInteresseTeste(
            DoacaoModel doacao,
            UsuarioModel instituicao,
            StatusInteresse status) {

        InteresseModel interesse = new InteresseModel();
        interesse.setDoacao(doacao);
        interesse.setInstituicao(instituicao);
        interesse.setStatus(status);

        return interesseRepository.saveAndFlush(interesse);
    }

    private DoacaoModel criarDoacaoTeste(
            UsuarioModel doador,
            StatusDoacao status) {

        DoacaoModel doacao = new DoacaoModel();
        doacao.setDoador(doador);
        doacao.setTitulo("Doação de teste");
        doacao.setCategoria(CategoriaDoacao.MOVEIS);
        doacao.setDescricao("Item em bom estado disponível para doação.");
        doacao.setEstado("SP");
        doacao.setCidade("São Paulo");
        doacao.setBairro("Centro");
        doacao.setStatus(status);

        return doacaoRepository.saveAndFlush(doacao);
    }

    private void salvarAvaliacaoTeste(
            UsuarioModel doador,
            UsuarioModel avaliado,
            int nota,
            boolean visivel) {

        DoacaoModel doacao = criarDoacaoTeste(
                doador, StatusDoacao.FINALIZADA);

        AvaliacaoModel avaliacao = new AvaliacaoModel();
        avaliacao.setDoacao(doacao);
        avaliacao.setAvaliador(doador);
        avaliacao.setAvaliado(avaliado);
        avaliacao.setNota(nota);
        avaliacao.setVisivel(visivel);

        avaliacaoRepository.saveAndFlush(avaliacao);
    }

    private void criarAvaliacaoTeste(
            DoacaoModel doacao,
            UsuarioModel avaliador,
            UsuarioModel avaliado,
            int nota,
            boolean visivel) {

        AvaliacaoModel avaliacao = new AvaliacaoModel();
        avaliacao.setDoacao(doacao);
        avaliacao.setAvaliador(avaliador);
        avaliacao.setAvaliado(avaliado);
        avaliacao.setNota(nota);
        avaliacao.setVisivel(visivel);

        avaliacaoRepository.saveAndFlush(avaliacao);
    }

    private UsuarioModel criarUsuarioTeste(TipoPerfil tipoPerfil) {
        String identificador = UUID.randomUUID().toString().replace("-", "");
        ThreadLocalRandom random = ThreadLocalRandom.current();

        String documento = tipoPerfil == TipoPerfil.DOADOR
                ? String.format(
                        "%011d",
                        random.nextLong(10_000_000_000L, 100_000_000_000L))
                : String.format(
                        "%014d",
                        random.nextLong(
                                10_000_000_000_000L,
                                100_000_000_000_000L));

        UsuarioModel usuario = new UsuarioModel();
        usuario.setNome("Usuário de teste");
        usuario.setDocumento(documento);
        usuario.setEmail("doacao-" + identificador + "@example.com");
        usuario.setTelefone("11999999999");
        usuario.setSenhaHash("hash-de-teste");
        usuario.setTipoPerfil(tipoPerfil);
        usuario.setSituacao(SituacaoUsuario.ATIVA);
        usuario.setTermosAceitosEm(LocalDateTime.now());
        usuario.setVersaoTermos("1.0");

        return usuarioRepository.saveAndFlush(usuario);
    }

    private String gerarToken(UsuarioModel usuario) {
        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("doarbem-api")
                .subject(usuario.getId().toString())
                .issuedAt(agora.minusSeconds(60))
                .expiresAt(agora.plusSeconds(300))
                .claim("roles", List.of("ROLE_" + usuario.getTipoPerfil().name()))
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(),
                        claims))
                .getTokenValue();
    }


    //Confirma que a desativação do doador cancela doações abertas e interesses ativos vinculados a elas
    @Test
void deveDesativarDoadorECancelarDoacoesEInteressesAtivos()
        throws Exception {

    UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
    UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

    DoacaoModel doacaoDisponivel = criarDoacaoInteresseTeste(
            doador,
            StatusDoacao.DISPONIVEL);

    DoacaoModel doacaoEmNegociacao = criarDoacaoInteresseTeste(
            doador,
            StatusDoacao.EM_NEGOCIACAO);

    InteresseModel interessePendente = criarInteresseTeste(
            doacaoDisponivel,
            instituicao,
            StatusInteresse.PENDENTE);

    InteresseModel interesseSelecionado = criarInteresseTeste(
            doacaoEmNegociacao,
            instituicao,
            StatusInteresse.SELECIONADO);

    mockMvc.perform(delete("/api/usuarios/meu-perfil")
            .header("Authorization", "Bearer " + gerarToken(doador)))
            .andExpect(status().isNoContent());

    usuarioRepository.flush();
    doacaoRepository.flush();
    interesseRepository.flush();

    assertEquals(
            SituacaoUsuario.INATIVA,
            usuarioRepository.findById(doador.getId()).orElseThrow()
                    .getSituacao());

    assertEquals(
            StatusDoacao.CANCELADA,
            doacaoRepository.findById(doacaoDisponivel.getId()).orElseThrow()
                    .getStatus());

    assertEquals(
            StatusDoacao.CANCELADA,
            doacaoRepository.findById(doacaoEmNegociacao.getId()).orElseThrow()
                    .getStatus());

    assertEquals(
            StatusInteresse.CANCELADO,
            interesseRepository.findById(interessePendente.getId()).orElseThrow()
                    .getStatus());

    assertEquals(
            StatusInteresse.CANCELADO,
            interesseRepository.findById(interesseSelecionado.getId())
                    .orElseThrow()
                    .getStatus());
}

// Confirma que a desativação da instituição cancela interesses pendentes, encerra negociação ativa e preserva os registros já finalizados.
@Test
void deveDesativarInstituicaoECancelarInteressesAtivos()
        throws Exception {

    UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
    UsuarioModel instituicao = criarUsuarioTeste(TipoPerfil.INSTITUICAO);

    DoacaoModel doacaoDisponivel = criarDoacaoInteresseTeste(
            doador,
            StatusDoacao.DISPONIVEL);

    DoacaoModel doacaoEmNegociacao = criarDoacaoInteresseTeste(
            doador,
            StatusDoacao.EM_NEGOCIACAO);

    DoacaoModel doacaoFinalizada = criarDoacaoInteresseTeste(
            doador,
            StatusDoacao.FINALIZADA);

    InteresseModel interessePendente = criarInteresseTeste(
            doacaoDisponivel,
            instituicao,
            StatusInteresse.PENDENTE);

    InteresseModel interesseSelecionado = criarInteresseTeste(
            doacaoEmNegociacao,
            instituicao,
            StatusInteresse.SELECIONADO);

    // Histórico: não pode ser alterado pela desativação.
    InteresseModel interesseHistorico = criarInteresseTeste(
            doacaoFinalizada,
            instituicao,
            StatusInteresse.SELECIONADO);

    mockMvc.perform(delete("/api/usuarios/meu-perfil")
            .header("Authorization", "Bearer " + gerarToken(instituicao)))
            .andExpect(status().isNoContent());

    usuarioRepository.flush();
    doacaoRepository.flush();
    interesseRepository.flush();

    assertEquals(
            SituacaoUsuario.INATIVA,
            usuarioRepository.findById(instituicao.getId()).orElseThrow()
                    .getSituacao());

    assertEquals(
            StatusInteresse.CANCELADO,
            interesseRepository.findById(interessePendente.getId()).orElseThrow()
                    .getStatus());

    assertEquals(
            StatusInteresse.CANCELADO,
            interesseRepository.findById(interesseSelecionado.getId())
                    .orElseThrow()
                    .getStatus());

    // A negociação foi encerrada e a doação voltou a ficar disponível.
    assertEquals(
            StatusDoacao.DISPONIVEL,
            doacaoRepository.findById(doacaoEmNegociacao.getId()).orElseThrow()
                    .getStatus());

    // O histórico permanece intacto.
    assertEquals(
            StatusDoacao.FINALIZADA,
            doacaoRepository.findById(doacaoFinalizada.getId()).orElseThrow()
                    .getStatus());

    assertEquals(
            StatusInteresse.SELECIONADO,
            interesseRepository.findById(interesseHistorico.getId()).orElseThrow()
                    .getStatus());
}

// Confirma que um token emitido antes da desativação deixa de ser aceito logo após a conta ficar inativa.
@Test
void deveRejeitarJwtValidoAposDesativacaoDaConta()
        throws Exception {

    UsuarioModel doador = criarUsuarioTeste(TipoPerfil.DOADOR);
    String token = gerarToken(doador);

    mockMvc.perform(delete("/api/usuarios/meu-perfil")
            .header("Authorization", "Bearer " + token))
            .andExpect(status().isNoContent());

    usuarioRepository.flush();

    mockMvc.perform(get("/api/usuarios/meu-perfil")
            .header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
}

//Confirma que uma pessoa sem autenticação não pode desativar uma conta.
@Test
void deveExigirAutenticacaoParaDesativarConta() throws Exception {
    mockMvc.perform(delete("/api/usuarios/meu-perfil"))
            .andExpect(status().isUnauthorized());
}


//Confirma que um CNPJ alfanumérico válido é aceito e armazenado corretamente.
@Test
void deveCadastrarInstituicaoComCnpjAlfanumericoValido()
        throws Exception {

    String email = "cnpj-alfa-" + UUID.randomUUID() + "@example.com";

    mockMvc.perform(post("/api/usuarios")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nome": "Instituição Alfa",
                  "documento": "12.ABC.345/01DE-35",
                  "email": "%s",
                  "telefone": "11999999999",
                  "senha": "Senha@123",
                  "versaoTermos": "1.0",
                  "aceitouTermos": true
                }
                """.formatted(email)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.tipoPerfil").value("INSTITUICAO"));

    UsuarioModel instituicao = usuarioRepository.findByEmail(email)
            .orElseThrow();

    assertEquals("12ABC34501DE35", instituicao.getDocumento());
    assertEquals(TipoPerfil.INSTITUICAO, instituicao.getTipoPerfil());
}

//Confirma que um CNPJ alfanumérico com dígitos verificadores inválidos é rejeitado.
@Test
void deveRejeitarCnpjAlfanumericoComDigitosVerificadoresInvalidos()
        throws Exception {

    mockMvc.perform(post("/api/usuarios")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nome": "Instituição CNPJ Inválido",
                  "documento": "12.ABC.345/01DE-36",
                  "email": "cnpj-invalido-%s@example.com",
                  "telefone": "11999999999",
                  "senha": "Senha@123",
                  "versaoTermos": "1.0",
                  "aceitouTermos": true
                }
                """.formatted(UUID.randomUUID())))
            .andExpect(status().isBadRequest());
}


}
