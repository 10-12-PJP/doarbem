package br.com.doarbem.dto;

public record InstituicaoSelecionadaDTO(
    Long id,
    String nome,
    ReputacaoResponseDTO reputacao
) {}
