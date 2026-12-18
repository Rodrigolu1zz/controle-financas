package com.financas.importacao.dto;

import com.financas.movimentacao.TipoMovimentacao;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ImportacaoConfirmarItemRequest(
        @NotBlank
        @Size(max = 120)
        String hashExterno,

        @NotNull
        LocalDate data,

        @NotBlank
        @Size(max = 200)
        String descricao,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal valor,

        @NotNull
        TipoMovimentacao tipo,

        @Size(max = 80)
        String categoria,

        Boolean salvarRegra
) {}