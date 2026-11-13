package br.com.doarbem.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collection;
import java.util.List;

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

    List<DoacaoModel> findByDoador_IdAndStatusIn(
        Long doadorId,
        Collection<StatusDoacao> statuses); // busca todas as doações abertas do doador para que possam ser marcadas como CANCELADAS
}
