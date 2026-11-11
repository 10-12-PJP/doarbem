package br.com.doarbem.controller;

import br.com.doarbem.dto.HistoricoInteresseResponseDTO;
import br.com.doarbem.dto.InteresseAcaoResponseDTO;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.StatusInteresse;
import br.com.doarbem.service.InteresseService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interesses")
public class InteresseController {

    private final InteresseService interesseService;

    public InteresseController(InteresseService interesseService) {
        this.interesseService = interesseService;
    }

    @GetMapping("/meus")
    public Page<HistoricoInteresseResponseDTO> listarMeusInteresses(
            @RequestParam(required = false) StatusInteresse statusInteresse,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "12") int tamanho,
            @RequestParam(defaultValue = "DESC") Sort.Direction ordenacao,
            @AuthenticationPrincipal Jwt jwt) {

        Long instituicaoId = Long.valueOf(jwt.getSubject());

        return interesseService.buscarHistoricoDaInstituicao(
            instituicaoId,
            statusInteresse,
            pagina,
            tamanho,
            ordenacao
        );
    }

    @PatchMapping("/{interesseId}/cancelamento")
    public ResponseEntity<InteresseAcaoResponseDTO> cancelar(
            @PathVariable Long interesseId,
            @AuthenticationPrincipal Jwt jwt) {

        Long instituicaoId = Long.valueOf(jwt.getSubject());
        InteresseModel interesse =
                interesseService.cancelar(interesseId, instituicaoId);

        InteresseAcaoResponseDTO resposta = new InteresseAcaoResponseDTO(
            interesse.getId(),
            interesse.getInstituicao().getNome(),
            interesse.getStatus(),
            interesse.getManifestadoEm()
        );

        return ResponseEntity.ok(resposta);
    }
}
