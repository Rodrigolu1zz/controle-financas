package com.financas.orcamento.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record OrcamentoRequest(
        @NotBlank(message = "Categoria é obrigatória")
        @Size(max = 80)
        String categoria,

        @NotNull(message = "Limite mensal é obrigatório")
        @Positive(message = "Limite mensal deve ser maior que zero")
        BigDecimal valorLimite
) {}