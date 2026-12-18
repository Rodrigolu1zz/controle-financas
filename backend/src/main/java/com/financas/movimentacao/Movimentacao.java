package com.financas.movimentacao;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "movimentacoes")
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "conta_id", nullable = false)
    private UUID contaId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "tipo_movimentacao")
    private TipoMovimentacao tipo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate data;

    @Column(length = 200)
    private String descricao;

    @Column(name = "despesa_id")
    private UUID despesaId;

    @Column(name = "receita_id")
    private UUID receitaId;

    @Column(name = "fatura_id")
    private UUID faturaId;

    @Column(name = "transferencia_id")
    private UUID transferenciaId;

    @Column(name = "hash_externo", length = 120)
    private String hashExterno;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Movimentacao() {}

    private Movimentacao(UUID contaId, TipoMovimentacao tipo, BigDecimal valor, LocalDate data, String descricao) {
        this.contaId = contaId;
        this.tipo = tipo;
        this.valor = valor;
        this.data = data != null ? data : LocalDate.now();
        this.descricao = descricao;
        this.criadoEm = OffsetDateTime.now();
    }

    public static Movimentacao avulsa(UUID contaId, TipoMovimentacao tipo, BigDecimal valor, LocalDate data, String descricao) {
        return new Movimentacao(contaId, tipo, valor, data, descricao);
    }

    public static Movimentacao deTransferencia(UUID contaId, TipoMovimentacao tipo, BigDecimal valor, LocalDate data, String descricao, UUID transferenciaId) {
        Movimentacao mov = new Movimentacao(contaId, tipo, valor, data, descricao);
        mov.transferenciaId = transferenciaId;
        return mov;
    }

    public static Movimentacao deDespesa(UUID contaId, BigDecimal valor, LocalDate data, String descricao, UUID despesaId) {
        Movimentacao mov = new Movimentacao(contaId, TipoMovimentacao.SAIDA, valor, data, descricao);
        mov.despesaId = despesaId;
        return mov;
    }

    public static Movimentacao deReceita(UUID contaId, BigDecimal valor, LocalDate data, String descricao, UUID receitaId) {
        Movimentacao mov = new Movimentacao(contaId, TipoMovimentacao.ENTRADA, valor, data, descricao);
        mov.receitaId = receitaId;
        return mov;
    }

    public static Movimentacao deFatura(UUID contaId, BigDecimal valor, LocalDate data, String descricao, UUID faturaId) {
        Movimentacao mov = new Movimentacao(contaId, TipoMovimentacao.SAIDA, valor, data, descricao);
        mov.faturaId = faturaId;
        return mov;
    }

    public void definirHashExterno(String hashExterno) {
        this.hashExterno = hashExterno;
    }

    public String getOrigem() {
        if (transferenciaId != null) return "TRANSFERENCIA";
        if (despesaId != null) return "DESPESA";
        if (receitaId != null) return "RECEITA";
        if (faturaId != null) return "FATURA";
        return "AVULSA";
    }

    public UUID getId() { return id; }
    public UUID getContaId() { return contaId; }
    public TipoMovimentacao getTipo() { return tipo; }
    public BigDecimal getValor() { return valor; }
    public LocalDate getData() { return data; }
    public String getDescricao() { return descricao; }
    public UUID getDespesaId() { return despesaId; }
    public UUID getReceitaId() { return receitaId; }
    public UUID getFaturaId() { return faturaId; }
    public UUID getTransferenciaId() { return transferenciaId; }
    public String getHashExterno() { return hashExterno; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}