package br.com.doarbem.controller;

import br.com.doarbem.dto.InteresseResponseDTO;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.service.AvaliacaoService;
import br.com.doarbem.service.InteresseService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interesses")
public class InteresseController {

    private final AvaliacaoService avaliacaoService;
    private final InteresseService interesseService;

    public InteresseController(
            AvaliacaoService avaliacaoService,
            InteresseService interesseService) {
        this.avaliacaoService = avaliacaoService;
        this.interesseService = interesseService;
    }

    @PatchMapping("/{interesseId}/cancelamento")
    public ResponseEntity<InteresseResponseDTO> cancelar(
            @PathVariable Long interesseId,
            @AuthenticationPrincipal Jwt jwt) {

        Long instituicaoId = Long.valueOf(jwt.getSubject());
        InteresseModel interesse =
                interesseService.cancelar(interesseId, instituicaoId);

        InteresseResponseDTO resposta = new InteresseResponseDTO(
            interesse.getId(),
            interesse.getInstituicao().getNome(),
            interesse.getStatus(),
            interesse.getManifestadoEm(),
            avaliacaoService.buscarReputacao(interesse.getInstituicao().getId())
        );

        return ResponseEntity.ok(resposta);
    }
}
