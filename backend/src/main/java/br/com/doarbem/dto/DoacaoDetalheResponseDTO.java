package br.com.doarbem.dto;

import java.time.LocalDateTime;

import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.StatusDoacao;

public record DoacaoDetalheResponseDTO(
    Long id,
    String titulo,
    String nomeDoador,
    CategoriaDoacao categoria,
    String descricao,
    String estado,
    String cidade,
    String bairro,
    StatusDoacao status,
    LocalDateTime criadoEm,
    LocalDateTime atualizadoEm,
    ReputacaoResponseDTO reputacao
) {}