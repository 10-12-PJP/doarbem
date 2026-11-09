package br.com.doarbem.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import jakarta.persistence.CheckConstraint;

@Entity
@Table(
    name = "tb_avaliacoes",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_avaliacoes_doacao_avaliador",
        columnNames = {"doacao_id", "avaliador_id"}
    ),
    check = {
        @CheckConstraint(
            name = "ck_avaliacoes_nota",
            constraint = "nota BETWEEN 1 AND 5"
        ),
        @CheckConstraint(
            name = "ck_avaliacoes_sem_autoavaliacao",
            constraint = "avaliador_id <> avaliado_id"
        )
    }
)

public class AvaliacaoModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doacao_id", nullable = false)
    private DoacaoModel doacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliador_id", nullable = false)
    private UsuarioModel avaliador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliado_id", nullable = false)
    private UsuarioModel avaliado;

    @NotNull 
    @Min(1)
    @Max(5)
    @Column(nullable = false, columnDefinition = "TINYINT")
    private Integer nota;

    @Column(length = 500)
    private String comentario;

    @Column(nullable = false)
    private boolean visivel = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "ocultado_em")
    private LocalDateTime ocultadoEm;

    public AvaliacaoModel() {
    }

    @PrePersist
    private void aoCriar() {
        criadoEm = LocalDateTime.now();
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

    public UsuarioModel getAvaliador() {
        return avaliador;
    }

    public void setAvaliador(UsuarioModel avaliador) {
        this.avaliador = avaliador;
    }

    public UsuarioModel getAvaliado() {
        return avaliado;
    }

    public void setAvaliado(UsuarioModel avaliado) {
        this.avaliado = avaliado;
    }

    public Integer getNota() {
        return nota;
    }

    public void setNota(Integer nota) {
        this.nota = nota;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }

    public boolean isVisivel() {
        return visivel;
    }

    public void setVisivel(boolean visivel) {
        this.visivel = visivel;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getOcultadoEm() {
        return ocultadoEm;
    }

    public void setOcultadoEm(LocalDateTime ocultadoEm) {
        this.ocultadoEm = ocultadoEm;
    }
}
