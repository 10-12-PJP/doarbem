package br.com.doarbem.dto;

import java.time.LocalDateTime;

import br.com.doarbem.model.CategoriaDoacao;
import br.com.doarbem.model.StatusDoacao;
import br.com.doarbem.model.StatusInteresse;

public record HistoricoInteresseResponseDTO(
    Long interesseId,
    Long doacaoId,
    String titulo,
    CategoriaDoacao categoria,
    String estado,
    String cidade,
    String bairro,
    StatusInteresse statusInteresse,
    StatusDoacao statusDoacao,
    LocalDateTime doacaoCriadoEm,
    LocalDateTime doacaoAtualizadoEm,
    LocalDateTime interesseManifestadoEm,
    LocalDateTime interesseAtualizadoEm,
    boolean podeAvaliar
) {}
