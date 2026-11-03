package br.com.doarbem.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties (ignoreUnknown = false)
public record AtualizarPerfilRequestDTO(
    @Size(max = 120, message = " O nome deve ter no máximo 120 caracteres.")
    String nome,

    @Email (message = "O e-mail deve ser válido.")
    @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
    String email,

    @Size (max = 11, message = "O telefone deve ter no máximo 11 caracteres.")
    @Pattern (regexp = "^[0-9()+\\\\s.-]+$", 
    message = "O telefone deve conter apenas números.")
    String telefone
) {

}
