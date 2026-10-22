package br.com.doarbem.service;

import java.util.Locale;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.repository.UsuarioRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        if (email == null || email.isBlank()) {
            throw new UsernameNotFoundException(
                "E-mail ou senha inválidos."
            );
        }

        String emailNormalizado =
                email.trim().toLowerCase(Locale.ROOT);

        UsuarioModel usuario = usuarioRepository
                .findByEmail(emailNormalizado)
                .orElseThrow(() ->
                    new UsernameNotFoundException(
                        "E-mail ou senha inválidos."
                    )
                );

        return User.withUsername(usuario.getEmail())
                .password(usuario.getSenhaHash())
                .authorities("ROLE_" + usuario.getTipoPerfil().name())
                .disabled(usuario.getSituacao()
                        != br.com.doarbem.model.SituacaoUsuario.ATIVA)
                .build();
    }
}
