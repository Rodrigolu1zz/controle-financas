package com.financas.cartao.dto;

import com.financas.despesa.Despesa;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ItemFaturaResponse(
        UUID id,
        String descricao,
        String categoria,
        BigDecimal valor,
        Short parcelaAtual,
        Short totalParcelas,
        LocalDate dataVencimento
) {
    public static ItemFaturaResponse de(Despesa d) {
        return new ItemFaturaResponse(
                d.getId(), d.getDescricao(), d.getCategoria(),
                d.getValorTotal(), d.getParcelaAtual(), d.getTotalParcelas(), d.getDataVencimento()
        );
    }
}