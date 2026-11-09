package br.com.doarbem.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "tb_interesses",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_interesses_doacao_instituicao",
        columnNames = {"doacao_id", "instituicao_id"}
    ))
public class InteresseModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doacao_id", nullable = false)
    private DoacaoModel doacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instituicao_id", nullable = false)
    private UsuarioModel instituicao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusInteresse status = StatusInteresse.PENDENTE;

    @Column(name = "manifestado_em", nullable = false)
    private LocalDateTime manifestadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    public InteresseModel() {
    }

    @PrePersist
    private void aoCriar() {
        LocalDateTime agora = LocalDateTime.now();
        manifestadoEm = agora;
        atualizadoEm = agora;
    }
    
    @PreUpdate
    private void aoAtualizar() {
        atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public DoacaoModel getDoacao() {
        return doacao;
    }

    public void setDoacao(DoacaoModel doacao) {
        this.doacao = doacao;
    }

    public UsuarioModel getInstituicao() {
        return instituicao;
    }

    public void setInstituicao(UsuarioModel instituicao) {
        this.instituicao = instituicao;
    }

    public StatusInteresse getStatus() {
        return status;
    }

    public void setStatus(StatusInteresse status) {
        this.status = status;
    }

    public LocalDateTime getManifestadoEm() {
        return manifestadoEm;
    }

    public void setManifestadoEm(LocalDateTime manifestadoEm) {
        this.manifestadoEm = manifestadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
