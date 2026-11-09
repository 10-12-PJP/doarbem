package br.com.doarbem.dto;

import java.time.LocalDateTime;

import br.com.doarbem.model.StatusInteresse;

public record InteresseResponseDTO(
    Long interesseId,
    String razaoSocial,
    StatusInteresse status,
    LocalDateTime manifestadoEm,
    ReputacaoResponseDTO reputacao
) {}
