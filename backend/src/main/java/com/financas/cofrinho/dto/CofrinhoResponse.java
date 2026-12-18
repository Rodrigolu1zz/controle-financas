package com.financas.cofrinho.dto;

import com.financas.cofrinho.Cofrinho;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

public record CofrinhoResponse(
        UUID id,
        UUID contaId,
        String nome,
        BigDecimal saldoAtual,
        BigDecimal metaValor,
        LocalDate dataMeta,
        int percentualMeta,
        boolean ativo
) {
    public static CofrinhoResponse de(Cofrinho c, BigDecimal saldoAtual) {
        BigDecimal saldo = saldoAtual != null ? saldoAtual : BigDecimal.ZERO;
        int percentual = 0;
        if (c.getMetaValor() != null && c.getMetaValor().compareTo(BigDecimal.ZERO) > 0) {
            percentual = saldo.multiply(BigDecimal.valueOf(100))
                    .divide(c.getMetaValor(), 0, RoundingMode.HALF_UP)
                    .min(BigDecimal.valueOf(100))
                    .max(BigDecimal.ZERO)
                    .intValue();
        }
        return new CofrinhoResponse(
                c.getId(),
                c.getContaId(),
                c.getNome(),
                saldo,
                c.getMetaValor(),
                c.getDataMeta(),
                percentual,
                c.isAtivo()
        );
    }
}