package br.com.doarbem.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CriarAvaliacaoRequestDTO(
    @NotNull(message = "A nota é obrigatória.")
    @Min(value = 1, message = "A nota deve ser de 1 a 5.")
    @Max(value = 5, message = "A nota deve ser de 1 a 5.")
    Integer nota,

    @Size(max = 500, message = "O comentário deve ter no máximo 500 caracteres.")
    String comentario
) {}