package br.com.doarbem.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import br.com.doarbem.model.StatusDoacao;

import br.com.doarbem.model.DoacaoModel;

public interface DoacaoRepository extends JpaRepository<DoacaoModel, Long> {

    Page<DoacaoModel> findByStatus(StatusDoacao status, Pageable pageable);
}
