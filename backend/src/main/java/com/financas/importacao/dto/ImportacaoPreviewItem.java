package com.financas.importacao.dto;

import com.financas.movimentacao.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ImportacaoPreviewItem(
        String hashExterno,
        LocalDate data,
        String descricao,
        BigDecimal valor,
        TipoMovimentacao tipo,
        String categoriaSugerida,
        boolean duplicado
) {}