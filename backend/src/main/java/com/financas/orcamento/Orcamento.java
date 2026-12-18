package com.financas.orcamento;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "orcamentos")
public class Orcamento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(name = "valor_limite", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorLimite;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Orcamento() {}

    public Orcamento(UUID usuarioId, String categoria, BigDecimal valorLimite) {
        this.usuarioId = usuarioId;
        this.categoria = categoria;
        this.valorLimite = valorLimite;
        this.criadoEm = OffsetDateTime.now();
    }

    public void atualizarLimite(BigDecimal valorLimite) {
        this.valorLimite = valorLimite;
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public String getCategoria() { return categoria; }
    public BigDecimal getValorLimite() { return valorLimite; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}