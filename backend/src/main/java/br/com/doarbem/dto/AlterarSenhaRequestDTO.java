package br.com.doarbem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AlterarSenhaRequestDTO(

    @NotBlank (message = "A senha atual é obrigatória.")
    String senhaAtual,

    @NotBlank (message = "A nova senha é obrigatória.")
    @Size (min = 8,
        max = 72,
        message = "A nova senha deve ter entre 8 e 72 caracteres.")
   @Pattern(
    regexp = "^(?=.*\\p{L})(?=.*[0-9])(?=.*[^\\p{L}\\p{N}\\s]).+$",
    message = "A nova senha deve conter pelo menos uma letra, um número e um caractere especial."
    )
    String novaSenha,

    @NotBlank (message = "A confirmação da nova senha é obrigatória.")
    String confirmacaoNovaSenha
) {

}
