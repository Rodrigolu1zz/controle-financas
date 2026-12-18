package com.financas.importacao.dto;

public record ImportacaoResultadoResponse(
        int importados,
        int ignoradosDuplicados,
        int regrasAprendidas
) {}