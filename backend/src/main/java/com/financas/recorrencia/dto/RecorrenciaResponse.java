package com.financas.recorrencia.dto;

import com.financas.recorrencia.Recorrencia;
import com.financas.recorrencia.TipoRecorrencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RecorrenciaResponse(
        UUID id,
        TipoRecorrencia tipo,
        String descricao,
        String categoria,
        BigDecimal valor,
        Short diaVencimento,
        LocalDate dataInicio,
        LocalDate dataFim,
        boolean ativa
) {
    public static RecorrenciaResponse de(Recorrencia r) {
        return new RecorrenciaResponse(
                r.getId(),
                r.getTipo(),
                r.getDescricao(),
                r.getCategoria(),
                r.getValor(),
                r.getDiaVencimento(),
                r.getDataInicio(),
                r.getDataFim(),
                r.isAtiva()
        );
    }
}