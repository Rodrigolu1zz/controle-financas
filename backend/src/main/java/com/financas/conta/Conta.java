package com.financas.conta;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "contas")
public class Conta {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false, length = 100)
    private String nome;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "tipo_conta")
    private TipoConta tipo;

    @Column(name = "saldo_inicial", nullable = false, precision = 12, scale = 2)
    private BigDecimal saldoInicial = BigDecimal.ZERO;

    @Column(name = "incluir_no_saldo_geral", nullable = false)
    private boolean incluirNoSaldoGeral = true;

    @Column(nullable = false)
    private boolean ativa = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Conta() {}

    public Conta(UUID usuarioId, String nome, TipoConta tipo, BigDecimal saldoInicial, boolean incluirNoSaldoGeral) {
        this.usuarioId = usuarioId;
        this.nome = nome;
        this.tipo = tipo;
        this.saldoInicial = saldoInicial != null ? saldoInicial : BigDecimal.ZERO;
        this.incluirNoSaldoGeral = incluirNoSaldoGeral;
        this.ativa = true;
        this.criadoEm = OffsetDateTime.now();
    }

    public void atualizar(String nome, TipoConta tipo, boolean incluirNoSaldoGeral) {
        this.nome = nome;
        this.tipo = tipo;
        this.incluirNoSaldoGeral = incluirNoSaldoGeral;
    }

    public void arquivar() {
        this.ativa = false;
    }

    public UUID getId() { return id; }
    public UUID getUsuarioId() { return usuarioId; }
    public String getNome() { return nome; }
    public TipoConta getTipo() { return tipo; }
    public BigDecimal getSaldoInicial() { return saldoInicial; }
    public boolean isIncluirNoSaldoGeral() { return incluirNoSaldoGeral; }
    public boolean isAtiva() { return ativa; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}