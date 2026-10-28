package br.com.doarbem.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import br.com.doarbem.model.StatusDoacao;

import br.com.doarbem.model.DoacaoModel;

public interface DoacaoRepository extends JpaRepository<DoacaoModel, Long> {

    @EntityGraph(attributePaths = "doador")
    Page<DoacaoModel> findByStatus(StatusDoacao status, Pageable pageable);

    @EntityGraph(attributePaths = "doador")
    Optional<DoacaoModel> findById(Long id);
}
