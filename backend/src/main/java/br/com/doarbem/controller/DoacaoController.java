package br.com.doarbem.controller;

import br.com.doarbem.dto.AtualizarDoacaoRequestDTO;
import br.com.doarbem.dto.ContatoResponseDTO;
import br.com.doarbem.dto.CriarDoacaoRequestDTO;
import br.com.doarbem.dto.DoacaoDetalheResponseDTO;
import br.com.doarbem.dto.DoacaoResponseDTO;
import br.com.doarbem.dto.InteresseResponseDTO;
import br.com.doarbem.dto.InteresseAcaoResponseDTO;
import br.com.doarbem.dto.HistoricoDoacaoResponseDTO;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.service.AvaliacaoService;
import br.com.doarbem.service.DoacaoService;
import br.com.doarbem.service.InteresseService;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;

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

    private final AvaliacaoService avaliacaoService;
    private final DoacaoService doacaoService;
    private final InteresseService interesseService;

    public DoacaoController(
            AvaliacaoService avaliacaoService,
            DoacaoService doacaoService,
            InteresseService interesseService) {
        this.avaliacaoService = avaliacaoService;
        this.doacaoService = doacaoService;
        this.interesseService = interesseService;
    }

    @PostMapping
    public ResponseEntity<DoacaoResponseDTO> criar(
            @Valid @RequestBody CriarDoacaoRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {

        Long doadorId = Long.valueOf(jwt.getSubject());
        DoacaoModel doacao = doacaoService.criar(request, doadorId);

        return ResponseEntity.status(HttpStatus.CREATED).body(paraResposta(doacao));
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

    @GetMapping("/minhas")
    public Page<HistoricoDoacaoResponseDTO> listarMinhasDoacoes(
            @RequestParam(required = false) StatusDoacao status,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "12") int tamanho,
            @RequestParam(defaultValue = "DESC") Sort.Direction ordenacao,
            @AuthenticationPrincipal Jwt jwt) {
            
        Long doadorId = Long.valueOf(jwt.getSubject());
            
        return doacaoService.buscarHistoricoDoDoador(
            doadorId,
            status,
            pagina,
            tamanho,
            ordenacao
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<DoacaoDetalheResponseDTO> buscarDisponivel(
            @PathVariable Long id) {

        DoacaoModel doacao = doacaoService.buscarDisponivelPorId(id);
        return ResponseEntity.ok(paraRespostaDetalhada(doacao));
    }

    @GetMapping("/{id}/interesses")
    public List<InteresseResponseDTO> listarInteressados(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        Long doadorId = Long.valueOf(jwt.getSubject());
        return interesseService.listarInteressados(id, doadorId);
    }

    @PostMapping("/{id}/interesses")
    public ResponseEntity<InteresseAcaoResponseDTO> manifestarInteresse(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        Long instituicaoId = Long.valueOf(jwt.getSubject());
        InteresseModel interesse = interesseService.manifestar(id, instituicaoId);

        InteresseAcaoResponseDTO resposta = new InteresseAcaoResponseDTO(
            interesse.getId(),
            interesse.getInstituicao().getNome(),
            interesse.getStatus(),
            interesse.getManifestadoEm()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @PatchMapping("/{doacaoId}/interesses/{interesseId}/selecao")
    public ResponseEntity<InteresseAcaoResponseDTO> selecionarInstituicao(
            @PathVariable Long doacaoId,
            @PathVariable Long interesseId,
            @AuthenticationPrincipal Jwt jwt) {
            
        Long doadorId = Long.valueOf(jwt.getSubject());
        InteresseModel interesse = interesseService.selecionar(
            doacaoId, interesseId, doadorId
        );
    
        InteresseAcaoResponseDTO resposta = new InteresseAcaoResponseDTO(
            interesse.getId(),
            interesse.getInstituicao().getNome(),
            interesse.getStatus(),
            interesse.getManifestadoEm()
        );
    
        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/{id}/contato")
    public ContatoResponseDTO consultarContato(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
            
        Long usuarioId = Long.valueOf(jwt.getSubject());
        return interesseService.consultarContato(id, usuarioId);
    }

    @PatchMapping("/{id}/encerramento-negociacao")
    public ResponseEntity<DoacaoResponseDTO> encerrarNegociacao(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        Long doadorId = Long.valueOf(jwt.getSubject());
        DoacaoModel doacao = interesseService.encerrarNegociacao(id, doadorId);

        return ResponseEntity.ok(paraResposta(doacao));
    }

    @PatchMapping("/{id}/finalizacao")
    public ResponseEntity<DoacaoResponseDTO> finalizarDoacao(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
            
        Long doadorId = Long.valueOf(jwt.getSubject());
        DoacaoModel doacao = interesseService.finalizarDoacao(id, doadorId);
            
        return ResponseEntity.ok(paraResposta(doacao));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<DoacaoResponseDTO> atualizar(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AtualizarDoacaoRequestDTO request) {

        Long doadorId = Long.valueOf(jwt.getSubject());
        DoacaoModel doacao = doacaoService.atualizar(id, doadorId, request);

        return ResponseEntity.ok(paraResposta(doacao));
    }

    @PatchMapping("/{id}/cancelamento")
    public ResponseEntity<DoacaoResponseDTO> cancelar(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
            
        Long doadorId = Long.valueOf(jwt.getSubject());
        DoacaoModel doacao = doacaoService.cancelar(id, doadorId);
            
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

    private DoacaoDetalheResponseDTO paraRespostaDetalhada(
            DoacaoModel doacao) {
        return new DoacaoDetalheResponseDTO(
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
            doacao.getAtualizadoEm(),
            avaliacaoService.buscarReputacao(doacao.getDoador().getId())
        );
    }
}
