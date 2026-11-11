package br.com.doarbem.dto;

import java.time.LocalDateTime;

import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.StatusDoacao;

public record HistoricoDoacaoResponseDTO(
    Long id,
    String titulo,
    CategoriaDoacao categoria,
    String estado,
    String cidade,
    String bairro,
    StatusDoacao status,
    LocalDateTime criadoEm,
    LocalDateTime atualizadoEm,
    InstituicaoSelecionadaDTO instituicaoSelecionada,
    Long quantidadeInteressesPendentes,
    boolean podeAvaliar
) {}
