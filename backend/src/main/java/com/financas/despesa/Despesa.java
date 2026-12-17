package com.financas.despesa;

import com.financas.shared.StatusLancamento;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "despesas")
public class Despesa {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(name = "fatura_id")
    private UUID faturaId;

    @Column(name = "recorrencia_id")
    private UUID recorrenciaId;

    @Column(name = "competencia_ano")
    private Short competenciaAno;

    @Column(name = "competencia_mes")
    private Short competenciaMes;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "data_vencimento", nullable = false)
    private LocalDate dataVencimento;

    @Column(name = "parcela_atual")
    private Short parcelaAtual;

    @Column(name = "total_parcelas")
    private Short totalParcelas;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "status_lancamento")
    private StatusLancamento status = StatusLancamento.PENDENTE;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Despesa() {}

    public Despesa(UUID usuarioId, String descricao, String categoria, BigDecimal valorTotal, LocalDate dataVencimento) {
        this.usuarioId = usuarioId;
        this.descricao = descricao;
        this.categoria = categoria;
        this.valorTotal = valorTotal;
        this.dataVencimento = dataVencimento != null ? dataVencimento : LocalDate.now();
        this.status = StatusLancamento.PENDENTE;
        this.criadoEm = OffsetDateTime.now();
    }

    public void vincularRecorrencia(UUID recorrenciaId, short competenciaAno, short competenciaMes) {
        this.recorrenciaId = recorrenciaId;
        this.competenciaAno = competenciaAno;
        this.competenciaMes = competenciaMes;
    }

    public void atualizar(String descricao, String categoria, BigDecimal valorTotal, LocalDate dataVencimento) {
        this.descricao = descricao;
        this.categoria = categoria;
        this.valorTotal = valorTotal;
        if (dataVencimento != null) {
            this.dataVencimento = dataVencimento;
        }
    }

    public void atualizarStatusPorValorPago(BigDecimal valorPago) {
        if (valorPago.compareTo(BigDecimal.ZERO) <= 0) {
            this.status = StatusLancamento.PENDENTE;
        } else if (valorPago.compareTo(this.valorTotal) >= 0) {
            this.status = StatusLancamento.CONCLUIDA;
        } else {
            this.status = StatusLancamento.PARCIAL;
        }
    }

    public void marcarComoConcluida() {
        this.status = StatusLancamento.CONCLUIDA;
    }

    public void marcarComoParcial() {
        this.status = StatusLancamento.PARCIAL;
    }

    public void cancelar() {
        this.status = StatusLancamento.CANCELADA;
    }

    public static Despesa deCartao(
            UUID usuarioId, UUID faturaId, String descricao, String categoria,
            BigDecimal valorParcela, LocalDate dataVencimento, short parcelaAtual, short totalParcelas) {
        Despesa d = new Despesa(usuarioId, descricao, categoria, valorParcela, dataVencimento);
        d.faturaId = faturaId;
        d.parcelaAtual = parcelaAtual;
        d.totalParcelas = totalParcelas;
        return d;
    }

    public static Despesa deRecorrencia(
            UUID usuarioId, UUID recorrenciaId, String descricao, String categoria,
            BigDecimal valorTotal, LocalDate dataVencimento, short competenciaAno, short competenciaMes) {
        Despesa d = new Despesa(usuarioId, descricao, categoria, valorTotal, dataVencimento);
        d.vincularRecorrencia(recorrenciaId, competenciaAno, competenciaMes);
        return d;
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public UUID getFaturaId() { return faturaId; }
    public UUID getRecorrenciaId() { return recorrenciaId; }
    public Short getCompetenciaAno() { return competenciaAno; }
    public Short getCompetenciaMes() { return competenciaMes; }
    public String getDescricao() { return descricao; }
    public String getCategoria() { return categoria; }
    public BigDecimal getValorTotal() { return valorTotal; }
    public LocalDate getDataVencimento() { return dataVencimento; }
    public Short getParcelaAtual() { return parcelaAtual; }
    public Short getTotalParcelas() { return totalParcelas; }
    public StatusLancamento getStatus() { return status; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}