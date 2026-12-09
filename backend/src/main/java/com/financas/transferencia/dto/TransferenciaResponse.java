package com.financas.transferencia.dto;

import com.financas.transferencia.Transferencia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransferenciaResponse(
        UUID id,
        UUID contaOrigemId,
        UUID contaDestinoId,
        BigDecimal valor,
        LocalDate data,
        String descricao
) {
    public static TransferenciaResponse de(Transferencia t) {
        return new TransferenciaResponse(
                t.getId(),
                t.getContaOrigemId(),
                t.getContaDestinoId(),
                t.getValor(),
                t.getData(),
                t.getDescricao()
        );
    }
}