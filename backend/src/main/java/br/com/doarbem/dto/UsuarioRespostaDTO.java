package br.com.doarbem.dto;

import br.com.doarbem.model.SituacaoUsuario;
import br.com.doarbem.model.TipoPerfil;

public record UsuarioRespostaDTO(
    Long id,
    String nome,
    String email,
    TipoPerfil tipoPerfil,
    SituacaoUsuario situacao
    ) {
}
