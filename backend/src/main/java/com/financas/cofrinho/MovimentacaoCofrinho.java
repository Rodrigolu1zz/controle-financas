package com.financas.cofrinho;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "movimentacoes_cofrinho")
public class MovimentacaoCofrinho {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "cofrinho_id", nullable = false)
    private UUID cofrinhoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TipoMovimentacaoCofrinho tipo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate data;

    @Column(length = 200)
    private String observacao;

    @Column(name = "movimentacao_id")
    private UUID movimentacaoId;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected MovimentacaoCofrinho() {}

    public MovimentacaoCofrinho(
            UUID cofrinhoId,
            TipoMovimentacaoCofrinho tipo,
            BigDecimal valor,
            LocalDate data,
            String observacao,
            UUID movimentacaoId) {
        this.cofrinhoId = cofrinhoId;
        this.tipo = tipo;
        this.valor = valor;
        this.data = data != null ? data : LocalDate.now();
        this.observacao = observacao;
        this.movimentacaoId = movimentacaoId;
        this.criadoEm = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getCofrinhoId() { return cofrinhoId; }
    public TipoMovimentacaoCofrinho getTipo() { return tipo; }
    public BigDecimal getValor() { return valor; }
    public LocalDate getData() { return data; }
    public String getObservacao() { return observacao; }
    public UUID getMovimentacaoId() { return movimentacaoId; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}