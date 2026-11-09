package br.com.doarbem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.doarbem.model.AvaliacaoModel;

public interface AvaliacaoRepository
        extends JpaRepository<AvaliacaoModel, Long> {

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
}