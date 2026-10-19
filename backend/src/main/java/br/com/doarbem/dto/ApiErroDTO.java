package br.com.doarbem.dto;

import java.time.LocalDateTime;

public record ApiErroDTO(
    LocalDateTime timestamp,
    int status,
    String erro,
    String mensagem
    ) {
}
