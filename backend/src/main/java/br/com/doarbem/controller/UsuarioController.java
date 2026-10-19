package br.com.doarbem.controller;

import br.com.doarbem.dto.UsuarioCadastroDTO;
import br.com.doarbem.dto.UsuarioRespostaDTO;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.service.UsuarioService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping
    public ResponseEntity<UsuarioRespostaDTO> cadastrar(
            @Valid @RequestBody UsuarioCadastroDTO dto) {

        UsuarioModel usuario = usuarioService.cadastrar(dto);

        UsuarioRespostaDTO resposta = new UsuarioRespostaDTO(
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
}
