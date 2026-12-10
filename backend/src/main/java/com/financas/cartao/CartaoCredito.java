package com.financas.cartao;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "cartoes_credito")
public class CartaoCredito {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(name = "limite_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal limiteTotal;

    @Column(name = "dia_fechamento", nullable = false)
    private Short diaFechamento;

    @Column(name = "dia_vencimento", nullable = false)
    private Short diaVencimento;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected CartaoCredito() {}

    public CartaoCredito(UUID usuarioId, String nome, BigDecimal limiteTotal, short diaFechamento, short diaVencimento) {
        this.usuarioId = usuarioId;
        this.nome = nome;
        this.limiteTotal = limiteTotal;
        this.diaFechamento = diaFechamento;
        this.diaVencimento = diaVencimento;
        this.ativo = true;
        this.criadoEm = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public String getNome() { return nome; }
    public BigDecimal getLimiteTotal() { return limiteTotal; }
    public Short getDiaFechamento() { return diaFechamento; }
    public Short getDiaVencimento() { return diaVencimento; }
    public boolean isAtivo() { return ativo; }
}