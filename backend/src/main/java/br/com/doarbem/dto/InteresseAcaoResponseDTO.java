package br.com.doarbem.dto;

import java.time.LocalDateTime;

import br.com.doarbem.model.StatusInteresse;

public record InteresseAcaoResponseDTO(
    Long interesseId,
    String razaoSocial,
    StatusInteresse status,
    LocalDateTime manifestadoEm
) {}
