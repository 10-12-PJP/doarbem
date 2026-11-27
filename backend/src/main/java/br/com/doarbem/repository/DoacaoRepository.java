package br.com.doarbem.repository;

import java.util.Collection;
import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.doarbem.model.StatusDoacao;

import br.com.doarbem.model.DoacaoModel;

public interface DoacaoRepository extends JpaRepository<DoacaoModel, Long>,
                JpaSpecificationExecutor<DoacaoModel> {

    @Override
    @EntityGraph(attributePaths = "doador")
    Page<DoacaoModel> findAll(Specification<DoacaoModel> specification, Pageable pageable);

    @EntityGraph(attributePaths = "doador")
    Page<DoacaoModel> findByStatus(StatusDoacao status, Pageable pageable);

    @EntityGraph(attributePaths = "doador")
    Optional<DoacaoModel> findById(Long id);

    @Query("""
        SELECT d
        FROM DoacaoModel d
        WHERE d.id <> :doacaoId
          AND d.status = :status
          AND LOWER(d.estado) = LOWER(:estado)
        ORDER BY CASE
            WHEN LOWER(d.cidade) = LOWER(:cidade)
             AND LOWER(d.bairro) = LOWER(:bairro) THEN 1
            WHEN LOWER(d.cidade) = LOWER(:cidade) THEN 2
            ELSE 3
        END,
        d.criadoEm DESC,
        d.id DESC
        """)
    List<DoacaoModel> buscarProximas(
        @Param("doacaoId") Long doacaoId,
        @Param("status") StatusDoacao status,
        @Param("estado") String estado,
        @Param("cidade") String cidade,
        @Param("bairro") String bairro,
        Pageable pageable
    );

    long countByDoador_IdAndStatusIn(
        Long doadorId,
        Collection<StatusDoacao> statuses
    );

    long countByDoador_IdAndStatus(Long doadorId, StatusDoacao status);

    List<DoacaoModel> findByDoador_IdAndStatusIn(
        Long doadorId,
        Collection<StatusDoacao> statuses); // busca todas as doações abertas do doador para que possam ser marcadas como CANCELADAS
}
