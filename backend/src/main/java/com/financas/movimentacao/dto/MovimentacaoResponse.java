package com.financas.movimentacao.dto;

import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MovimentacaoResponse(
        UUID id,
        UUID contaId,
        TipoMovimentacao tipo,
        BigDecimal valor,
        LocalDate data,
        String descricao,
        String origem,
        UUID transferenciaId
) {
    public static MovimentacaoResponse de(Movimentacao m) {
        return new MovimentacaoResponse(
                m.getId(),
                m.getContaId(),
                m.getTipo(),
                m.getValor(),
                m.getData(),
                m.getDescricao(),
                m.getOrigem(),
                m.getTransferenciaId()
        );
    }
}