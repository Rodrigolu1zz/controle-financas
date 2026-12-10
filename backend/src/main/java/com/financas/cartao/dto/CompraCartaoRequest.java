package com.financas.cartao.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CompraCartaoRequest(
        @NotBlank(message = "Descrição é obrigatória")
        @Size(max = 200)
        String descricao,

        @NotBlank(message = "Categoria é obrigatória")
        @Size(max = 80)
        String categoria,

        @NotNull(message = "Valor total é obrigatório")
        @Positive(message = "Valor deve ser maior que zero")
        BigDecimal valorTotal,

        @Min(value = 1, message = "Mínimo de 1 parcela")
        @Max(value = 48, message = "Máximo de 48 parcelas")
        Short totalParcelas,

        LocalDate dataCompra
) {}