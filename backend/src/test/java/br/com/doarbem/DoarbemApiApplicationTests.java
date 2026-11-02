
package br.com.doarbem;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.model.SituacaoUsuario;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.TipoPerfil;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.repository.DoacaoRepository;
import br.com.doarbem.repository.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DoarbemApiApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private DoacaoRepository doacaoRepository;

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

    private long contarDoacoesDisponiveis() {
        return doacaoRepository
                .findByStatus(StatusDoacao.DISPONIVEL, Pageable.unpaged())
                .getTotalElements();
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
}