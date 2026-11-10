package br.com.doarbem.controller;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.doarbem.dto.CriarAvaliacaoRequestDTO;
import br.com.doarbem.model.AvaliacaoModel;
import br.com.doarbem.service.AvaliacaoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/doacoes/{doacaoId}/avaliacoes")
public class AvaliacaoController {

    private final AvaliacaoService avaliacaoService;

    public AvaliacaoController(AvaliacaoService avaliacaoService) {
        this.avaliacaoService = avaliacaoService;
    }

    @PostMapping
    public ResponseEntity<CriarAvaliacaoResponseDTO> criar(
            @PathVariable Long doacaoId,
            @Valid @RequestBody CriarAvaliacaoRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {

        Long avaliadorId = Long.valueOf(jwt.getSubject());
        AvaliacaoModel avaliacao =
            avaliacaoService.criar(doacaoId, avaliadorId, request);

        CriarAvaliacaoResponseDTO resposta = new CriarAvaliacaoResponseDTO(
            avaliacao.getId(),
            avaliacao.getDoacao().getId(),
            avaliacao.getNota(),
            avaliacao.getCriadoEm()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    public record CriarAvaliacaoResponseDTO(
        Long id,
        Long doacaoId,
        Integer nota,
        LocalDateTime criadoEm
    ) {}
}
