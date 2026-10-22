package br.com.doarbem.service;

import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import br.com.doarbem.dto.LoginRequestDTO;
import br.com.doarbem.dto.LoginResponseDTO;
import br.com.doarbem.repository.UsuarioRepository;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final TokenService tokenService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UsuarioRepository usuarioRepository,
            TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.tokenService = tokenService;
    }

    public LoginResponseDTO login(LoginRequestDTO request) {
        String email = request.email()
            .trim()
            .toLowerCase(Locale.ROOT);

        Authentication autenticacao = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                email,
                request.senha()
            )
        );

        var usuario = usuarioRepository.findByEmail(email)
            .orElseThrow(() ->
                new UsernameNotFoundException("E-mail ou senha inválidos.")
            );

        String token = tokenService.gerarToken(usuario);

        return new LoginResponseDTO(token);
    }
}
