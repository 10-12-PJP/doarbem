package br.com.doarbem.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.doarbem.model.DoacaoModel;

public interface DoacaoRepository extends JpaRepository<DoacaoModel, Long> {

}
