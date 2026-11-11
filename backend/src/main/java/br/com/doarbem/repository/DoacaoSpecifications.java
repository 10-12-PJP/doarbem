package br.com.doarbem.repository;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.DoacaoModel;
import br.com.doarbem.model.StatusDoacao;

public final class DoacaoSpecifications {

    private DoacaoSpecifications() {
    }

    public static Specification<DoacaoModel> doDoador(Long doadorId) {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.equal(root.get("doador").get("id"), doadorId);
    }
    
    public static Specification<DoacaoModel> comStatus(StatusDoacao status) {
        return (root, query, criteriaBuilder) -> {
            if (status == null) {
                return null;
            }
            return criteriaBuilder.equal(root.get("status"), status);
        };
    }

    public static Specification<DoacaoModel> comCategoria(CategoriaDoacao categoria) {
        return (root, query, criteriaBuilder) -> {
            if (categoria == null) {
                return null;
            }
            return criteriaBuilder.equal(root.get("categoria"), categoria);
        };
    }

    public static Specification<DoacaoModel> comEstado(String estado) {
        return (root, query, criteriaBuilder) -> {
            if (estado == null || estado.isBlank()) {
                return null;
            }

            return criteriaBuilder.equal(root.get("estado"), estado);
        };
    }

    public static Specification<DoacaoModel> comCidade(String cidade) {
        return (root, query, criteriaBuilder) -> {
            if (cidade == null || cidade.isBlank()) {
                return null;
            }

            return criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("cidade")),
                cidade.trim().toLowerCase(Locale.ROOT)
            );
        };
    }

    public static Specification<DoacaoModel> comBairro(String bairro) {
        return (root, query, criteriaBuilder) -> {
            if (bairro == null || bairro.isBlank()) {
                return null;
            }

            return criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("bairro")),
                bairro.trim().toLowerCase(Locale.ROOT)
            );
        };
    }

    public static Specification<DoacaoModel> comTermo(String termo) {
        return (root, query, criteriaBuilder) -> {
            if (termo == null || termo.isBlank()) {
                return null;
            }

            String termoNormalizado = "%"
                + termo.trim().toLowerCase(Locale.ROOT)
                + "%";
            return criteriaBuilder.or(
                criteriaBuilder.like(
                    criteriaBuilder.lower(root.get("titulo")),
                    termoNormalizado
                ),
                criteriaBuilder.like(
                    criteriaBuilder.lower(root.get("descricao")),
                    termoNormalizado
                )
            );
        };
    }
}