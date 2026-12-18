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
        BigDecimal totalCofrinhos,
        BigDecimal saldoLivre,
        boolean incluirNoSaldoGeral,
        String codigoBanco,
        String agencia,
        String numeroConta,
        boolean ativa
) {
    public static ContaResponse de(Conta conta, BigDecimal saldoAtual) {
        return de(conta, saldoAtual, BigDecimal.ZERO);
    }

    public static ContaResponse de(Conta conta, BigDecimal saldoAtual, BigDecimal totalCofrinhos) {
        BigDecimal atual = saldoAtual != null ? saldoAtual : BigDecimal.ZERO;
        BigDecimal cofrinhos = totalCofrinhos != null ? totalCofrinhos : BigDecimal.ZERO;
        return new ContaResponse(
                conta.getId(),
                conta.getNome(),
                conta.getTipo(),
                conta.getSaldoInicial(),
                atual,
                cofrinhos,
                atual.subtract(cofrinhos),
                conta.isIncluirNoSaldoGeral(),
                conta.getCodigoBanco(),
                conta.getAgencia(),
                conta.getNumeroConta(),
                conta.isAtiva()
        );
    }
}