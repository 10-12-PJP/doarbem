package br.com.doarbem.dto;

import br.com.doarbem.model.CategoriaDoacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CriarDoacaoRequestDTO(
    @NotBlank(message = "O título é obrigatório.")
    @Size(min = 5, max = 80, message = "O título deve ter entre 5 e 80 caracteres.")
    String titulo,

    @NotNull(message = "A categoria é obrigatória.")
    CategoriaDoacao categoria,

    @NotBlank(message = "A descrição é obrigatória.")
    @Size(min = 20, max = 600, message = "A descrição deve ter entre 20 e 600 caracteres.")
    String descricao,

    @NotBlank(message = "O estado é obrigatório.")
    @Pattern(
        regexp = "(?i)^(AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO)$",
        message = "Informe uma sigla válida de estado."
    )
    String estado,

    @NotBlank(message = "A cidade é obrigatória.")
    @Size(max = 100, message = "A cidade deve ter no máximo 100 caracteres.")
    String cidade,

    @NotBlank(message = "O bairro é obrigatório.")
    @Size(max = 100, message = "O bairro deve ter no máximo 100 caracteres.")
    String bairro
) {}
