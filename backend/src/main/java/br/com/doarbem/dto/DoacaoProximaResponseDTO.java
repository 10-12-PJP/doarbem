package br.com.doarbem.dto;

import java.time.LocalDateTime;

import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.StatusDoacao;

public record DoacaoProximaResponseDTO(
    Long id,
    String titulo,
    CategoriaDoacao categoria,
    LocalDateTime criadoEm,
    String bairro,
    String cidade,
    String estado,
    StatusDoacao status
) {}
