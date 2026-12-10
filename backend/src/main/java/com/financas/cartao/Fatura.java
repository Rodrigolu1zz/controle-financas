package com.financas.cartao;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "faturas")
public class Fatura {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "cartao_id", nullable = false)
    private UUID cartaoId;

    @Column(name = "mes_referencia", nullable = false)
    private Short mesReferencia;

    @Column(name = "ano_referencia", nullable = false)
    private Short anoReferencia;

    @Column(name = "data_fechamento", nullable = false)
    private LocalDate dataFechamento;

    @Column(name = "data_vencimento", nullable = false)
    private LocalDate dataVencimento;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "status_fatura")
    private StatusFatura status = StatusFatura.ABERTA;

    protected Fatura() {}

    public Fatura(UUID cartaoId, short mesReferencia, short anoReferencia, LocalDate dataFechamento, LocalDate dataVencimento) {
        this.cartaoId = cartaoId;
        this.mesReferencia = mesReferencia;
        this.anoReferencia = anoReferencia;
        this.dataFechamento = dataFechamento;
        this.dataVencimento = dataVencimento;
        this.status = StatusFatura.ABERTA;
    }

    public void atualizarStatusPorPagamento(BigDecimal valorTotal, BigDecimal valorPago) {
        if (valorPago.compareTo(BigDecimal.ZERO) <= 0) {
            this.status = StatusFatura.ABERTA;
        } else if (valorPago.compareTo(valorTotal) >= 0) {
            this.status = StatusFatura.PAGA;
        } else {
            this.status = StatusFatura.PARCIAL;
        }
    }

    public UUID getId() { return id; }
    public UUID getCartaoId() { return cartaoId; }
    public Short getMesReferencia() { return mesReferencia; }
    public Short getAnoReferencia() { return anoReferencia; }
    public LocalDate getDataFechamento() { return dataFechamento; }
    public LocalDate getDataVencimento() { return dataVencimento; }
    public StatusFatura getStatus() { return status; }
}