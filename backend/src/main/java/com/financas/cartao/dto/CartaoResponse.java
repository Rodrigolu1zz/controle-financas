package com.financas.cartao.dto;

import com.financas.cartao.CartaoCredito;

import java.math.BigDecimal;
import java.util.UUID;

public record CartaoResponse(
        UUID id,
        String nome,
        BigDecimal limiteTotal,
        BigDecimal limiteUsado,
        BigDecimal limiteDisponivel,
        Short diaFechamento,
        Short diaVencimento
) {
    public static CartaoResponse de(CartaoCredito c, BigDecimal limiteUsado) {
        BigDecimal disponivel = c.getLimiteTotal().subtract(limiteUsado);
        return new CartaoResponse(
                c.getId(), c.getNome(), c.getLimiteTotal(),
                limiteUsado, disponivel, c.getDiaFechamento(), c.getDiaVencimento()
        );
    }
}