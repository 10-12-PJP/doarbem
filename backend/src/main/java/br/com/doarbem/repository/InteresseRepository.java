package br.com.doarbem.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.doarbem.dto.InstituicaoSelecionadaProjection;
import br.com.doarbem.dto.InteressesDoacaoProjection;
import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.StatusInteresse;

public interface InteresseRepository
        extends JpaRepository<InteresseModel, Long>,
                JpaSpecificationExecutor<InteresseModel> {

    boolean existsByDoacao_IdAndInstituicao_IdAndStatusIn(
            Long doacaoId,
            Long instituicaoId,
            Collection<StatusInteresse> statuses);

    @EntityGraph(attributePaths = "instituicao")
    List<InteresseModel> findByDoacao_IdAndStatusInOrderByManifestadoEmAsc(
            Long doacaoId,
            Collection<StatusInteresse> statuses);

    @Override
    @EntityGraph(attributePaths = "doacao")
    Page<InteresseModel> findAll(
            Specification<InteresseModel> specification,
            Pageable pageable
    );

    @Query("""
        SELECT i.doacao.id AS doacaoId,
               COUNT(i.id) AS quantidadeInteresses
        FROM InteresseModel i
        WHERE i.doacao.id IN :doacaoIds
          AND i.status IN :statuses
        GROUP BY i.doacao.id
        """)
    List<InteressesDoacaoProjection> contarInteressesPorDoacaoIds(
        @Param("doacaoIds") Collection<Long> doacaoIds,
        @Param("statuses") Collection<StatusInteresse> statuses
    );

    @Query("""
        SELECT i.doacao.id AS doacaoId,
               instituicao.id AS instituicaoId,
               instituicao.nome AS nome
        FROM InteresseModel i
        JOIN i.instituicao instituicao
        WHERE i.doacao.id IN :doacaoIds
          AND i.status = :status
        """)
    List<InstituicaoSelecionadaProjection> buscarInstituicoesSelecionadas(
        @Param("doacaoIds") Collection<Long> doacaoIds,
        @Param("status") StatusInteresse status
    );

    Optional<InteresseModel> findByDoacao_IdAndInstituicao_Id(
            Long doacaoId,
            Long instituicaoId);

    long countByInstituicao_Id(Long instituicaoId);

    long countByInstituicao_IdAndStatus(
        Long instituicaoId,
        StatusInteresse status
    );

    List<InteresseModel> findByInstituicao_IdAndStatus(
        Long instituicaoId,
        StatusInteresse status); //Busca todas os interesses abertos para que possam ser marcados como CANCELADA
}
