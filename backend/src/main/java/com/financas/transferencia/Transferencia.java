package com.financas.transferencia;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "transferencias")
public class Transferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(name = "conta_origem_id", nullable = false)
    private UUID contaOrigemId;

    @Column(name = "conta_destino_id", nullable = false)
    private UUID contaDestinoId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate data;

    @Column(length = 200)
    private String descricao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Transferencia() {}

    public Transferencia(UUID usuarioId, UUID contaOrigemId, UUID contaDestinoId, BigDecimal valor, LocalDate data, String descricao) {
        this.usuarioId = usuarioId;
        this.contaOrigemId = contaOrigemId;
        this.contaDestinoId = contaDestinoId;
        this.valor = valor;
        this.data = data != null ? data : LocalDate.now();
        this.descricao = descricao;
        this.criadoEm = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public UUID getContaOrigemId() { return contaOrigemId; }
    public UUID getContaDestinoId() { return contaDestinoId; }
    public BigDecimal getValor() { return valor; }
    public LocalDate getData() { return data; }
    public String getDescricao() { return descricao; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}