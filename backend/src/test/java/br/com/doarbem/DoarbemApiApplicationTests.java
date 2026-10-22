package br.com.doarbem;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

@SpringBootTest
@AutoConfigureMockMvc
class DoarbemApiApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

	@Autowired
	private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Test
    void deveRetornar401QuandoTokenEstiverExpirado() throws Exception {
        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("doarbem-api")
            .subject("usuario-teste")
            .issuedAt(agora.minusSeconds(120))
            .expiresAt(agora.minusSeconds(60))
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

	@Test
	void deveAceitarTokenValido() throws Exception {
    	Instant agora = Instant.now();

    	JwtClaimsSet claims = JwtClaimsSet.builder()
        	.issuer("doarbem-api")
        	.subject("usuario-teste")
        	.issuedAt(agora.minusSeconds(60))
        	.expiresAt(agora.plusSeconds(300))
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
}