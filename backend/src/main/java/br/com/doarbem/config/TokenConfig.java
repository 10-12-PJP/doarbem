package br.com.doarbem.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import br.com.doarbem.model.SituacaoUsuario;
import br.com.doarbem.repository.UsuarioRepository;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration
public class TokenConfig {

    @Bean
    SecretKey jwtSecretKey(@Value("${jwt.secret}") String secretBase64) {
        // Decodifica a chave segredo JWT.
        byte[] keyBytes = Base64.getDecoder().decode(secretBase64);

        // Verifica se a chave tem pelo menos 256 bits (32 bytes).
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                "A chave JWT deve ter pelo menos 32 bytes."
            );
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    JwtDecoder jwtDecoder(
            SecretKey jwtSecretKey,
            @Value("${jwt.issuer}") String issuer,
            OAuth2TokenValidator<Jwt> activeAccountValidator) {

        // Verifica a assinatura usando a chave secreta e aceita somente HS256.
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
            .macAlgorithm(MacAlgorithm.HS256)
            .build();

        // Valida as datas padrão do JWT, o issuer esperado e a situação atual da conta.
        decoder.setJwtValidator(
            new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                activeAccountValidator
            )
        );
        return decoder;
    }

    @Bean
    OAuth2TokenValidator<Jwt> activeAccountValidator(
            UsuarioRepository usuarioRepository) {

        return jwt -> {
            Long usuarioId;

            try {
                // O sub deve ter o ID do usuário associado ao token.
                usuarioId = Long.valueOf(jwt.getSubject());
            } catch (NumberFormatException ex) {
                return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Token inválido.", null)
                );
            }

            boolean contaAtiva = usuarioRepository.findById(usuarioId)
                .map(usuario ->
                    usuario.getSituacao() == SituacaoUsuario.ATIVA
                )
                .orElse(false);

            // Rejeita tokens de usuários com conta inativa.
            if (contaAtiva) {
                return OAuth2TokenValidatorResult.success();
            }

            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "Token inválido.", null)
            );
        };
    }
}
