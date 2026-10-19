package br.com.doarbem.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.doarbem.model.UsuarioModel;

public interface UsuarioRepository extends JpaRepository<UsuarioModel, Long> {
    boolean existsByEmail(String email); // Verificar se o email já existe
    boolean existsByDocumento(String documento); // Verificar se o cnpj ou cpf já existe
}
