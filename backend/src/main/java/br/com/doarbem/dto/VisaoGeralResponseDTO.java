package br.com.doarbem.dto;

import br.com.doarbem.model.TipoPerfil;

public record VisaoGeralResponseDTO(
    TipoPerfil tipoPerfil,
    long totalDoacoesPublicadas,
    long totalDoacoesFinalizadas,
    long totalInteressesManifestados,
    long totalInteressesSelecionados,
    double mediaReputacao,
    long quantidadeAvaliacoes
) {}
