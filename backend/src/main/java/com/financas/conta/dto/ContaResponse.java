package com.financas.conta.dto;

import com.financas.conta.Conta;
import com.financas.conta.TipoConta;

import java.math.BigDecimal;
import java.util.UUID;

public record ContaResponse(
        UUID id,
        String nome,
        TipoConta tipo,
        BigDecimal saldoInicial,
        BigDecimal saldoAtual,
        boolean incluirNoSaldoGeral,
        boolean ativa
) {
    public static ContaResponse de(Conta conta, BigDecimal saldoAtual) {
        return new ContaResponse(
                conta.getId(),
                conta.getNome(),
                conta.getTipo(),
                conta.getSaldoInicial(),
                saldoAtual,
                conta.isIncluirNoSaldoGeral(),
                conta.isAtiva()
        );
    }
}