package br.com.doarbem.repository;

import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.StatusInteresse;

public interface InteresseRepository extends JpaRepository<InteresseModel, Long> {

    boolean existsByDoacao_IdAndInstituicao_IdAndStatusIn(
            Long doacaoId,
            Long instituicaoId,
            Collection<StatusInteresse> statuses);
}
