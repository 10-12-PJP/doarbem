package br.com.doarbem.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.StatusInteresse;

public interface InteresseRepository extends JpaRepository<InteresseModel, Long> {

    boolean existsByDoacao_IdAndInstituicao_IdAndStatusIn(
            Long doacaoId,
            Long instituicaoId,
            Collection<StatusInteresse> statuses);

    @EntityGraph(attributePaths = "instituicao")
    List<InteresseModel> findByDoacao_IdAndStatusInOrderByCriadoEmAsc(
            Long doacaoId,
            Collection<StatusInteresse> statuses);
}
