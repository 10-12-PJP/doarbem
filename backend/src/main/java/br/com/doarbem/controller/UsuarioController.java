package br.com.doarbem.controller;

import br.com.doarbem.dto.AlterarSenhaRequestDTO;
import br.com.doarbem.dto.AtualizarPerfilRequestDTO;
import br.com.doarbem.dto.CadastroRequestDTO;
import br.com.doarbem.dto.CadastroResponseDTO;
import br.com.doarbem.dto.UsuarioPerfilResponseDTO;
import br.com.doarbem.dto.VisaoGeralResponseDTO;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.service.UsuarioService;
import br.com.doarbem.service.VisaoGeralService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final VisaoGeralService visaoGeralService;

    public UsuarioController(
            UsuarioService usuarioService,
            VisaoGeralService visaoGeralService) {
        this.usuarioService = usuarioService;
        this.visaoGeralService = visaoGeralService;
    }

    @PostMapping
    public ResponseEntity<CadastroResponseDTO> cadastrar(
            @Valid @RequestBody CadastroRequestDTO dto) {

        UsuarioModel usuario = usuarioService.cadastrar(dto);

        CadastroResponseDTO resposta = new CadastroResponseDTO(
            usuario.getId(),
            usuario.getNome(),
            usuario.getEmail(),
            usuario.getTipoPerfil(),
            usuario.getSituacao()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(resposta);
    }

    @GetMapping("/meu-perfil")
    public ResponseEntity<UsuarioPerfilResponseDTO> obterMeuPerfil(@AuthenticationPrincipal Jwt jwt) {
        Long usuarioId = Long.valueOf(jwt.getSubject());

        return ResponseEntity.ok(usuarioService.buscarMeuPerfil(usuarioId));
    }

    @GetMapping("/meu-resumo")
    public ResponseEntity<VisaoGeralResponseDTO> obterMeuResumo(
            @AuthenticationPrincipal Jwt jwt) {
        Long usuarioId = Long.valueOf(jwt.getSubject());

        return ResponseEntity.ok(visaoGeralService.buscarResumo(usuarioId));
    }

    @PatchMapping("/meu-perfil")
    public ResponseEntity<UsuarioPerfilResponseDTO> atualizarMeuPerfil(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody AtualizarPerfilRequestDTO dto) {

            Long usuarioId = Long.valueOf(jwt.getSubject());

            return ResponseEntity.ok(usuarioService.atualizarMeuPerfil(usuarioId, dto));
        }

    @PatchMapping ("/meu-perfil/alterar-senha")
    public ResponseEntity<Void> alterarSenha(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody AlterarSenhaRequestDTO dto) {

            Long usuarioId = Long.valueOf(jwt.getSubject());

            usuarioService.alterarMinhaSenha(usuarioId, dto);

            return ResponseEntity.noContent().build();
            
        }
    
    @DeleteMapping ("/meu-perfil")
    public ResponseEntity<Void> desativarMinhaConta(@AuthenticationPrincipal Jwt jwt) {

        Long usuarioId = Long.valueOf(jwt.getSubject());

        usuarioService.desativarMinhaConta(usuarioId);

        return ResponseEntity.noContent().build();
    }
}  
