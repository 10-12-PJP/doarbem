package br.com.doarbem.service;

import java.time.LocalDateTime;
import java.util.HashMap;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

import br.com.doarbem.dto.ContatoResponseDTO;
import br.com.doarbem.dto.InteresseAcaoResponseDTO;
import br.com.doarbem.dto.HistoricoInteresseResponseDTO;
import br.com.doarbem.dto.InteresseResponseDTO;
import br.com.doarbem.dto.ReputacaoResponseDTO;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.SituacaoUsuario;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.StatusInteresse;
import br.com.doarbem.model.TipoPerfil;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.repository.DoacaoRepository;
import br.com.doarbem.repository.InteresseRepository;
import br.com.doarbem.repository.InteresseSpecifications;
import br.com.doarbem.repository.UsuarioRepository;

@Service
public class InteresseService {

    private final InteresseRepository interesseRepository;
    private final DoacaoRepository doacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AvaliacaoService avaliacaoService;

    public InteresseService(
            InteresseRepository interesseRepository,
            DoacaoRepository doacaoRepository,
            UsuarioRepository usuarioRepository,
            AvaliacaoService avaliacaoService) {
        this.interesseRepository = interesseRepository;
        this.doacaoRepository = doacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.avaliacaoService = avaliacaoService;
    }

    private UsuarioModel buscarInstituicaoValida(Long instituicaoId) {
        UsuarioModel instituicao = usuarioRepository.findById(instituicaoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Instituição não encontrada."
            ));

        if (instituicao.getTipoPerfil() != TipoPerfil.INSTITUICAO) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente instituições podem demonstrar interesse."
            );
        }

        if (instituicao.getSituacao() != SituacaoUsuario.ATIVA) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "A conta da instituição está inativa."
            );
        }
        return instituicao;
    }

    private DoacaoModel buscarDoacaoDisponivel(Long doacaoId) {
        return doacaoRepository.findById(doacaoId)
            .filter(doacao -> doacao.getStatus() == StatusDoacao.DISPONIVEL)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));
    }

    @Transactional
    public InteresseModel manifestar(Long doacaoId, Long instituicaoId) {
        UsuarioModel instituicao = buscarInstituicaoValida(instituicaoId);
        DoacaoModel doacao = buscarDoacaoDisponivel(doacaoId);
    
        var interesseExistente =
            interesseRepository.findByDoacao_IdAndInstituicao_Id(
                doacaoId,
                instituicaoId
            );
        
        if (interesseExistente.isPresent()) {
            InteresseModel existente = interesseExistente.get();
        
            if (existente.getStatus() == StatusInteresse.CANCELADO) {
                existente.setStatus(StatusInteresse.PENDENTE);
                existente.setManifestadoEm(LocalDateTime.now());
                return interesseRepository.save(existente);
            }
        
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A instituição já possui um interesse registrado nesta doação."
            );
        }
    
        InteresseModel interesse = new InteresseModel();
        interesse.setDoacao(doacao);
        interesse.setInstituicao(instituicao);
    
        return interesseRepository.save(interesse);
    }

    @Transactional
    public InteresseModel cancelar(Long interesseId, Long instituicaoId) {
        UsuarioModel instituicao = buscarInstituicaoValida(instituicaoId);

        InteresseModel interesse = interesseRepository.findById(interesseId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Interesse não encontrado."
            ));

        if (!interesse.getInstituicao().getId().equals(instituicao.getId())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "A instituição não pode cancelar o interesse de outro usuário."
            );
        }

        if (interesse.getStatus() != StatusInteresse.PENDENTE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Somente interesses pendentes podem ser cancelados."
            );
        }

        interesse.setStatus(StatusInteresse.CANCELADO);
        return interesseRepository.save(interesse);
    }

    @Transactional(readOnly = true)
    public List<InteresseResponseDTO> listarInteressados(
            Long doacaoId,
            Long doadorId) {

        DoacaoModel doacao = doacaoRepository.findById(doacaoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));

        if (!doacao.getDoador().getId().equals(doadorId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente o doador proprietário pode consultar os interessados."
            );
        }

        List<InteresseModel> interesses = interesseRepository
        .findByDoacao_IdAndStatusInOrderByManifestadoEmAsc(
            doacaoId,
            List.of(StatusInteresse.PENDENTE, StatusInteresse.SELECIONADO)
        );
    
    Map<Long, ReputacaoResponseDTO> reputacoes =
        avaliacaoService.buscarReputacoes(
            interesses.stream()
                .map(interesse -> interesse.getInstituicao().getId())
                .toList()
        );
    
    return interesses.stream()
        .map(interesse -> new InteresseResponseDTO(
            interesse.getId(),
            interesse.getInstituicao().getNome(),
            interesse.getStatus(),
            interesse.getManifestadoEm(),
            reputacoes.get(interesse.getInstituicao().getId())
        ))
    .toList();
    }

    @Transactional
    public InteresseAcaoResponseDTO selecionar(
            Long doacaoId,
            Long interesseId,
            Long doadorId) {

        DoacaoModel doacao = buscarDoacaoDisponivel(doacaoId);

        if (!doacao.getDoador().getId().equals(doadorId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente o doador proprietário pode selecionar uma instituição."
            );
        }

        InteresseModel interesse = interesseRepository.findById(interesseId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Interesse não encontrado."
            ));

        if (!interesse.getDoacao().getId().equals(doacaoId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Interesse não encontrado para esta doação."
            );
        }

        if (interesse.getStatus() != StatusInteresse.PENDENTE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Somente interesses pendentes podem ser selecionados."
            );
        }

        interesse.setStatus(StatusInteresse.SELECIONADO);
        doacao.setStatus(StatusDoacao.EM_NEGOCIACAO);

        interesseRepository.save(interesse);
        doacaoRepository.save(doacao);

        return new InteresseAcaoResponseDTO(
            interesse.getId(),
            interesse.getInstituicao().getNome(),
            interesse.getStatus(),
            interesse.getManifestadoEm()
        );
    }

    @Transactional(readOnly = true)
    public ContatoResponseDTO consultarContato(Long doacaoId, Long usuarioId) {
        DoacaoModel doacao = doacaoRepository.findById(doacaoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));
        
        List<InteresseModel> selecionados =
            interesseRepository.findByDoacao_IdAndStatusInOrderByManifestadoEmAsc(
                doacaoId,
                List.of(StatusInteresse.SELECIONADO)
            );
        
        if (selecionados.size() != 1) {
            if (!doacao.getDoador().getId().equals(usuarioId)) {
                throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Somente os participantes da negociação podem consultar os contatos."
                );
            }
        
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A doação não possui uma instituição selecionada."
            );
        }
    
        InteresseModel selecionado = selecionados.get(0);
        Long instituicaoId = selecionado.getInstituicao().getId();
        Long doadorId = doacao.getDoador().getId();
    
        if (!doadorId.equals(usuarioId) && !instituicaoId.equals(usuarioId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente os participantes da negociação podem consultar os contatos."
            );
        }
    
        if (doacao.getStatus() != StatusDoacao.EM_NEGOCIACAO) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Os contatos só estão disponíveis durante uma negociação."
            );
        }
    
        UsuarioModel contato = doadorId.equals(usuarioId)
            ? selecionado.getInstituicao()
            : doacao.getDoador();
    
        return new ContatoResponseDTO(
            contato.getNome(),
            contato.getEmail(),
            contato.getTelefone()
        );
    }

    @Transactional
    public DoacaoModel encerrarNegociacao(Long doacaoId, Long doadorId) {
        DoacaoModel doacao = doacaoRepository.findById(doacaoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));

        if (!doacao.getDoador().getId().equals(doadorId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente o doador proprietário pode encerrar a negociação."
            );
        }

        if (doacao.getStatus() != StatusDoacao.EM_NEGOCIACAO) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Somente doações em negociação podem ser encerradas."
            );
        }

        List<InteresseModel> selecionados =
            interesseRepository.findByDoacao_IdAndStatusInOrderByManifestadoEmAsc(
                doacaoId,
                List.of(StatusInteresse.SELECIONADO)
            );

        if (selecionados.size() != 1) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A doação não possui exatamente uma instituição selecionada."
            );
        }

        InteresseModel interesseSelecionado = selecionados.get(0);
        interesseSelecionado.setStatus(StatusInteresse.CANCELADO);
        doacao.setStatus(StatusDoacao.DISPONIVEL);

        interesseRepository.save(interesseSelecionado);
        return doacaoRepository.save(doacao);
    }

    @Transactional
    public DoacaoModel finalizarDoacao(Long doacaoId, Long doadorId) {
        DoacaoModel doacao = doacaoRepository.findById(doacaoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));
        
        if (!doacao.getDoador().getId().equals(doadorId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente o doador proprietário pode finalizar a doação."
            );
        }
    
        if (doacao.getStatus() != StatusDoacao.EM_NEGOCIACAO) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Somente doações em negociação podem ser finalizadas."
            );
        }
    
        List<InteresseModel> selecionados =
            interesseRepository.findByDoacao_IdAndStatusInOrderByManifestadoEmAsc(
                doacaoId,
                List.of(StatusInteresse.SELECIONADO)
            );
        
        if (selecionados.size() != 1) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A doação não possui exatamente uma instituição selecionada."
            );
        }
    
        List<InteresseModel> pendentes =
            interesseRepository.findByDoacao_IdAndStatusInOrderByManifestadoEmAsc(
                doacaoId,
                List.of(StatusInteresse.PENDENTE)
            );
        
        pendentes.forEach(interesse ->
            interesse.setStatus(StatusInteresse.NAO_SELECIONADO)
        );
    
        interesseRepository.saveAll(pendentes);
    
        doacao.setStatus(StatusDoacao.FINALIZADA);
        return doacaoRepository.save(doacao);
    }

    @Transactional(readOnly = true)
    public Page<InteresseModel> listarHistoricoDaInstituicao(
            Long instituicaoId,
            StatusInteresse statusInteresse,
            int pagina,
            int tamanho,
            Sort.Direction ordenacao) {

        validarPaginacaoHistorico(pagina, tamanho, ordenacao);
        buscarInstituicaoValida(instituicaoId);

        Specification<InteresseModel> filtros =
            InteresseSpecifications.daInstituicao(instituicaoId)
                .and(InteresseSpecifications.comStatusInteresse(statusInteresse));

        var paginacao = PageRequest.of(
            pagina,
            tamanho,
            Sort.by(ordenacao, InteresseModel::getManifestadoEm)
                .and(Sort.by(ordenacao, InteresseModel::getId))
        );

        return interesseRepository.findAll(filtros, paginacao);
    }

    @Transactional(readOnly = true)
    public Page<HistoricoInteresseResponseDTO> buscarHistoricoDaInstituicao(
            Long instituicaoId,
            StatusInteresse statusInteresse,
            int pagina,
            int tamanho,
            Sort.Direction ordenacao) {

        Page<InteresseModel> interesses = listarHistoricoDaInstituicao(
            instituicaoId,
            statusInteresse,
            pagina,
            tamanho,
            ordenacao
        );

        List<Long> doacaoIdsElegiveis = interesses.getContent().stream()
            .filter(interesse ->
                interesse.getStatus() == StatusInteresse.SELECIONADO
                    && interesse.getDoacao().getStatus()
                        == StatusDoacao.FINALIZADA
            )
            .map(interesse -> interesse.getDoacao().getId())
            .toList();

        List<Long> doacaoIdsAvaliadas =
            avaliacaoService.buscarDoacaoIdsAvaliadas(
                instituicaoId,
                doacaoIdsElegiveis
            );

        Map<Long, Long> quantidadesSelecionadosPorDoacao = new HashMap<>();
        if (!doacaoIdsElegiveis.isEmpty()) {
            interesseRepository.contarInteressesPorDoacaoIds(
                doacaoIdsElegiveis,
                List.of(StatusInteresse.SELECIONADO)
            ).forEach(item -> quantidadesSelecionadosPorDoacao.put(
                item.getDoacaoId(),
                item.getQuantidadeInteresses()
            ));
        }

        return interesses.map(interesse -> {
            DoacaoModel doacao = interesse.getDoacao();
            boolean podeAvaliar =
                interesse.getStatus() == StatusInteresse.SELECIONADO
                    && doacao.getStatus() == StatusDoacao.FINALIZADA
                    && quantidadesSelecionadosPorDoacao.getOrDefault(
                        doacao.getId(), 0L
                    ) == 1L
                    && !doacaoIdsAvaliadas.contains(doacao.getId());

            return new HistoricoInteresseResponseDTO(
                interesse.getId(),
                doacao.getId(),
                doacao.getTitulo(),
                doacao.getCategoria(),
                doacao.getEstado(),
                doacao.getCidade(),
                doacao.getBairro(),
                interesse.getStatus(),
                doacao.getStatus(),
                doacao.getCriadoEm(),
                doacao.getAtualizadoEm(),
                interesse.getManifestadoEm(),
                interesse.getAtualizadoEm(),
                podeAvaliar
            );
        });
    }

    private void validarPaginacaoHistorico(
            int pagina,
            int tamanho,
            Sort.Direction ordenacao) {

        if (pagina < 0 || tamanho < 1 || tamanho > 12 || ordenacao == null) {
            throw new IllegalArgumentException(
                "Informe página válida, tamanho entre 1 e 12 e ordenação ASC ou DESC."
            );
        }
    }
}
