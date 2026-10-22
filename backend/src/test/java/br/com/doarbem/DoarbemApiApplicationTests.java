package br.com.doarbem;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.doarbem.model.SituacaoUsuario;
import br.com.doarbem.model.TipoPerfil;
import br.com.doarbem.model.UsuarioModel;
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
                claims
            )
        ).getTokenValue();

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
                claims
            )
        ).getTokenValue();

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
                claims
            )
        ).getTokenValue();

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
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_DOADOR")));
    }

    private UsuarioModel criarUsuarioTeste(SituacaoUsuario situacao) {
        String identificador = UUID.randomUUID().toString().replace("-", "");
        String documento = String.format(
            "%011d",
            ThreadLocalRandom.current().nextLong(10_000_000_000L, 100_000_000_000L)
        );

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
                claims
            )
        ).getTokenValue();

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
}