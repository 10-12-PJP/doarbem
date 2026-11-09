package br.com.doarbem.dto;

import java.time.LocalDateTime;

import br.com.doarbem.model.SituacaoUsuario;
import br.com.doarbem.model.TipoPerfil;

public record UsuarioPerfilResponseDTO( 
    Long id,
    String nome,
    String documento,
    String email,
    String telefone,
    TipoPerfil tipoPerfil,
    SituacaoUsuario situacao,
    LocalDateTime criadoEm,
    ReputacaoResponseDTO reputacao) {
  
}  
