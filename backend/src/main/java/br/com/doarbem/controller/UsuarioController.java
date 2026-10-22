package br.com.doarbem.controller;

import br.com.doarbem.dto.CadastroRequestDTO;
import br.com.doarbem.dto.CadastroResponseDTO;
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
}
