package br.com.doarbem.controller;

import br.com.doarbem.dto.CriarDoacaoRequestDTO;
import br.com.doarbem.dto.DoacaoResponseDTO;
import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.service.DoacaoService;
import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/doacoes")
public class DoacaoController {

    private final DoacaoService doacaoService;

    public DoacaoController(DoacaoService doacaoService) {
        this.doacaoService = doacaoService;
    }

    @PostMapping
    public ResponseEntity<DoacaoResponseDTO> criar(
            @Valid @RequestBody CriarDoacaoRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {

        Long doadorId = Long.valueOf(jwt.getSubject());
        DoacaoModel doacao = doacaoService.criar(request, doadorId);

        DoacaoResponseDTO resposta = new DoacaoResponseDTO(
            doacao.getId(),
            doacao.getTitulo(),
            doacao.getDoador().getNome(),
            doacao.getCategoria(),
            doacao.getDescricao(),
            doacao.getEstado(),
            doacao.getCidade(),
            doacao.getBairro(),
            doacao.getStatus(),
            doacao.getCriadoEm(),
            doacao.getAtualizadoEm()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @GetMapping
    public Page<DoacaoResponseDTO> listarDisponiveis(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "12") int tamanho,
            @RequestParam(required = false) CategoriaDoacao categoria,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String cidade,
            @RequestParam(required = false) String bairro,
            @RequestParam(required = false) String termo,
            @RequestParam(defaultValue = "DESC") Sort.Direction ordenacao) {

        return doacaoService.listarDisponiveis(
                pagina, tamanho, categoria, estado, cidade, bairro, termo, ordenacao)
            .map(this::paraResposta);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DoacaoResponseDTO> buscarDisponivel(
            @PathVariable Long id) {

        DoacaoModel doacao = doacaoService.buscarDisponivelPorId(id);
        return ResponseEntity.ok(paraResposta(doacao));
    }

    private DoacaoResponseDTO paraResposta(DoacaoModel doacao) {
        return new DoacaoResponseDTO(
            doacao.getId(),
            doacao.getTitulo(),
            doacao.getDoador().getNome(),
            doacao.getCategoria(),
            doacao.getDescricao(),
            doacao.getEstado(),
            doacao.getCidade(),
            doacao.getBairro(),
            doacao.getStatus(),
            doacao.getCriadoEm(),
            doacao.getAtualizadoEm()
        );
    }
}