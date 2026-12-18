package com.financas.importacao;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "regras_categorizacao")
public class RegraCategorizacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(name = "padrao_texto", nullable = false, length = 120)
    private String padraoTexto;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(nullable = false, length = 15)
    private String tipo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected RegraCategorizacao() {}

    public RegraCategorizacao(UUID usuarioId, String padraoTexto, String categoria, String tipo) {
        this.usuarioId = usuarioId;
        this.padraoTexto = padraoTexto;
        this.categoria = categoria;
        this.tipo = tipo;
        this.criadoEm = OffsetDateTime.now();
    }

    public void atualizarCategoria(String categoria) {
        this.categoria = categoria;
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public String getPadraoTexto() { return padraoTexto; }
    public String getCategoria() { return categoria; }
    public String getTipo() { return tipo; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}