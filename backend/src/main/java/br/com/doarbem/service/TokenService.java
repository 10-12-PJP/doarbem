package br.com.doarbem.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import br.com.doarbem.model.UsuarioModel;

@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final String issuer;

    public TokenService(
            JwtEncoder jwtEncoder,
            @Value("${jwt.issuer}") String issuer) {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
    }

    public String gerarToken(UsuarioModel usuario) {
        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(usuario.getId().toString())
            .issuedAt(agora)
            .expiresAt(agora.plus(60, ChronoUnit.MINUTES))
            .claim(
                "roles",
                List.of("ROLE_" + usuario.getTipoPerfil().name())
            )
            .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return jwtEncoder
            .encode(JwtEncoderParameters.from(header, claims))
            .getTokenValue();
    }
}
