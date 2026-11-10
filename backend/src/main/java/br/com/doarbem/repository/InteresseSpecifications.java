package br.com.doarbem.repository;

import org.springframework.data.jpa.domain.Specification;

import br.com.doarbem.model.InteresseModel;
import br.com.doarbem.model.StatusInteresse;

public final class InteresseSpecifications {

    private InteresseSpecifications() {
    }

    public static Specification<InteresseModel> daInstituicao(
            Long instituicaoId) {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.equal(
                root.get("instituicao").get("id"),
                instituicaoId
            );
    }

    public static Specification<InteresseModel> comStatusInteresse(
            StatusInteresse status) {
        return (root, query, criteriaBuilder) -> {
            if (status == null) {
                return null;
            }
            return criteriaBuilder.equal(root.get("status"), status);
        };
    }

}