package com.financas.recorrencia;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "recorrencias")
public class Recorrencia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoRecorrencia tipo;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "dia_vencimento", nullable = false)
    private Short diaVencimento;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Column(nullable = false)
    private boolean ativa = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Recorrencia() {}

    public Recorrencia(
            UUID usuarioId,
            TipoRecorrencia tipo,
            String descricao,
            String categoria,
            BigDecimal valor,
            short diaVencimento,
            LocalDate dataInicio,
            LocalDate dataFim) {
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.descricao = descricao;
        this.categoria = categoria;
        this.valor = valor;
        this.diaVencimento = diaVencimento;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.ativa = true;
        this.criadoEm = OffsetDateTime.now();
    }

    public void atualizar(String descricao, String categoria, BigDecimal valor, short diaVencimento, LocalDate dataFim) {
        this.descricao = descricao;
        this.categoria = categoria;
        this.valor = valor;
        this.diaVencimento = diaVencimento;
        this.dataFim = dataFim;
    }

    public void definirAtiva(boolean ativa) {
        this.ativa = ativa;
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public TipoRecorrencia getTipo() { return tipo; }
    public String getDescricao() { return descricao; }
    public String getCategoria() { return categoria; }
    public BigDecimal getValor() { return valor; }
    public Short getDiaVencimento() { return diaVencimento; }
    public LocalDate getDataInicio() { return dataInicio; }
    public LocalDate getDataFim() { return dataFim; }
    public boolean isAtiva() { return ativa; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}