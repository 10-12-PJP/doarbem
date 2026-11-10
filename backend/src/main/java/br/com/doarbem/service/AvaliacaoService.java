package br.com.doarbem.service;

import java.util.List;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.doarbem.dto.CriarAvaliacaoRequestDTO;
import br.com.doarbem.dto.ReputacaoResponseDTO;
import br.com.doarbem.model.AvaliacaoModel;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.StatusInteresse;
import br.com.doarbem.model.UsuarioModel;
import br.com.doarbem.repository.AvaliacaoRepository;
import br.com.doarbem.repository.DoacaoRepository;
import br.com.doarbem.repository.InteresseRepository;

@Service
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final DoacaoRepository doacaoRepository;
    private final InteresseRepository interesseRepository;

    public AvaliacaoService(
            AvaliacaoRepository avaliacaoRepository,
            DoacaoRepository doacaoRepository,
            InteresseRepository interesseRepository) {
        this.avaliacaoRepository = avaliacaoRepository;
        this.doacaoRepository = doacaoRepository;
        this.interesseRepository = interesseRepository;
    }

    @Transactional
    public AvaliacaoModel criar(
            Long doacaoId,
            Long avaliadorId,
            CriarAvaliacaoRequestDTO request) {

        DoacaoModel doacao = doacaoRepository.findById(doacaoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Doação não encontrada."
            ));

        if (doacao.getStatus() != StatusDoacao.FINALIZADA) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Só é possível avaliar uma doação finalizada."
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

        UsuarioModel doador = doacao.getDoador();
        UsuarioModel instituicao = selecionados.get(0).getInstituicao();
        UsuarioModel avaliado;

        if (doador.getId().equals(avaliadorId)) {
            avaliado = instituicao;
        } else if (instituicao.getId().equals(avaliadorId)) {
            avaliado = doador;
        } else {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Somente participantes da doação podem avaliá-la."
            );
        }

        if (avaliacaoRepository.existsByDoacao_IdAndAvaliador_Id(
                doacaoId, avaliadorId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Você já avaliou esta doação."
            );
        }

        AvaliacaoModel avaliacao = new AvaliacaoModel();
        avaliacao.setDoacao(doacao);
        avaliacao.setAvaliador(
            doador.getId().equals(avaliadorId) ? doador : instituicao
        );
        avaliacao.setAvaliado(avaliado);
        avaliacao.setNota(request.nota());
        avaliacao.setComentario(request.comentario());

        return avaliacaoRepository.save(avaliacao);
    }

    @Transactional(readOnly = true)
    public ReputacaoResponseDTO buscarReputacao(Long usuarioId) {
        Double media =
            avaliacaoRepository.calcularMediaPublicaPorAvaliadoId(usuarioId);

        long quantidade =
            avaliacaoRepository.countByAvaliado_IdAndVisivelTrue(usuarioId);

        return new ReputacaoResponseDTO(media, quantidade);
    }

    @Transactional(readOnly = true)
    public Map<Long, ReputacaoResponseDTO> buscarReputacoes(
            Collection<Long> usuarioIds) {

        if (usuarioIds == null || usuarioIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, ReputacaoResponseDTO> reputacoes = new HashMap<>();

        for (Long usuarioId : usuarioIds) {
            reputacoes.putIfAbsent(
                usuarioId,
                new ReputacaoResponseDTO(null, 0)
            );
        }

        avaliacaoRepository
            .buscarReputacoesPublicasPorUsuarioIds(reputacoes.keySet())
            .forEach(item -> reputacoes.put(
                item.getUsuarioId(),
                new ReputacaoResponseDTO(
                    item.getMedia(),
                    item.getQuantidadeAvaliacoes()
                )
            ));

        return reputacoes;
    }

    @Transactional(readOnly = true)
    public List<Long> buscarDoacaoIdsAvaliadas(
            Long avaliadorId,
            Collection<Long> doacaoIds) {
            
        if (doacaoIds == null || doacaoIds.isEmpty()) {
            return List.of();
        }
    
        return avaliacaoRepository.buscarDoacaoIdsAvaliadas(
            avaliadorId,
            doacaoIds
        );
    }
}
