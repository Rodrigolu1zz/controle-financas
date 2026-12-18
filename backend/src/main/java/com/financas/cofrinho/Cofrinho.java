package com.financas.cofrinho;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "cofrinhos")
public class Cofrinho {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(name = "conta_id", nullable = false)
    private UUID contaId;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(name = "meta_valor", precision = 12, scale = 2)
    private BigDecimal metaValor;

    @Column(name = "data_meta")
    private LocalDate dataMeta;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Cofrinho() {}

    public Cofrinho(UUID usuarioId, UUID contaId, String nome, BigDecimal metaValor, LocalDate dataMeta) {
        this.usuarioId = usuarioId;
        this.contaId = contaId;
        this.nome = nome;
        this.metaValor = metaValor;
        this.dataMeta = dataMeta;
        this.ativo = true;
        this.criadoEm = OffsetDateTime.now();
    }

    public void atualizar(String nome, BigDecimal metaValor, LocalDate dataMeta) {
        this.nome = nome;
        this.metaValor = metaValor;
        this.dataMeta = dataMeta;
    }

    public void encerrar() {
        this.ativo = false;
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public UUID getContaId() { return contaId; }
    public String getNome() { return nome; }
    public BigDecimal getMetaValor() { return metaValor; }
    public LocalDate getDataMeta() { return dataMeta; }
    public boolean isAtivo() { return ativo; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}