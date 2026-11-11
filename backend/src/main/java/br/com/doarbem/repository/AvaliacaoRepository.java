package br.com.doarbem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

import br.com.doarbem.dto.ReputacaoAgrupadaProjection;
import br.com.doarbem.model.AvaliacaoModel;

public interface AvaliacaoRepository extends JpaRepository<AvaliacaoModel, Long> {

    boolean existsByDoacao_IdAndAvaliador_Id(
        Long doacaoId,
        Long avaliadorId
    );

    long countByAvaliado_IdAndVisivelTrue(Long avaliadoId);

    @Query("""
        SELECT AVG(a.nota)
        FROM AvaliacaoModel a
        WHERE a.avaliado.id = :avaliadoId
          AND a.visivel = true
        """)
    Double calcularMediaPublicaPorAvaliadoId(
        @Param("avaliadoId") Long avaliadoId
    );

    @Query("""
        SELECT a.avaliado.id AS usuarioId,
               AVG(a.nota) AS media,
               COUNT(a.id) AS quantidadeAvaliacoes
        FROM AvaliacaoModel a
        WHERE a.visivel = true
          AND a.avaliado.id IN :usuarioIds
        GROUP BY a.avaliado.id
        """)
    List<ReputacaoAgrupadaProjection> buscarReputacoesPublicasPorUsuarioIds(
        @Param("usuarioIds") Collection<Long> usuarioIds
    );

    @Query("""
        SELECT a.doacao.id
        FROM AvaliacaoModel a
        WHERE a.avaliador.id = :avaliadorId
          AND a.doacao.id IN :doacaoIds
        """)
    List<Long> buscarDoacaoIdsAvaliadas(
        @Param("avaliadorId") Long avaliadorId,
        @Param("doacaoIds") Collection<Long> doacaoIds
    );
}