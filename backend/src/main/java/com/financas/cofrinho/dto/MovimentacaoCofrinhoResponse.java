package com.financas.cofrinho.dto;

import com.financas.cofrinho.MovimentacaoCofrinho;
import com.financas.cofrinho.TipoMovimentacaoCofrinho;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MovimentacaoCofrinhoResponse(
        UUID id,
        UUID cofrinhoId,
        TipoMovimentacaoCofrinho tipo,
        BigDecimal valor,
        LocalDate data,
        String observacao
) {
    public static MovimentacaoCofrinhoResponse de(MovimentacaoCofrinho m) {
        return new MovimentacaoCofrinhoResponse(
                m.getId(),
                m.getCofrinhoId(),
                m.getTipo(),
                m.getValor(),
                m.getData(),
                m.getObservacao()
        );
    }
}