package com.financas.receita;

import com.financas.shared.StatusLancamento;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "receitas")
public class Receita {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(name = "valor_previsto", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorPrevisto;

    @Column(name = "data_prevista", nullable = false)
    private LocalDate dataPrevista;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "status_lancamento")
    private StatusLancamento status = StatusLancamento.PENDENTE;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Receita() {}

    public Receita(UUID usuarioId, String descricao, String categoria, BigDecimal valorPrevisto, LocalDate dataPrevista) {
        this.usuarioId = usuarioId;
        this.descricao = descricao;
        this.categoria = categoria;
        this.valorPrevisto = valorPrevisto;
        this.dataPrevista = dataPrevista != null ? dataPrevista : LocalDate.now();
        this.status = StatusLancamento.PENDENTE;
        this.criadoEm = OffsetDateTime.now();
    }

    public void atualizar(String descricao, String categoria, BigDecimal valorPrevisto, LocalDate dataPrevista) {
        this.descricao = descricao;
        this.categoria = categoria;
        this.valorPrevisto = valorPrevisto;
        if (dataPrevista != null) {
            this.dataPrevista = dataPrevista;
        }
    }

    public void atualizarStatusPorValorRecebido(BigDecimal valorRecebido) {
        if (valorRecebido.compareTo(BigDecimal.ZERO) <= 0) {
            this.status = StatusLancamento.PENDENTE;
        } else if (valorRecebido.compareTo(this.valorPrevisto) >= 0) {
            this.status = StatusLancamento.CONCLUIDA;
        } else {
            this.status = StatusLancamento.PARCIAL;
        }
    }

    public void cancelar() {
        this.status = StatusLancamento.CANCELADA;
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public String getDescricao() { return descricao; }
    public String getCategoria() { return categoria; }
    public BigDecimal getValorPrevisto() { return valorPrevisto; }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public StatusLancamento getStatus() { return status; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}