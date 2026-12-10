package com.financas.cartao.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CartaoRequest(
        @NotBlank(message = "Nome do cartão é obrigatório")
        @Size(max = 100)
        String nome,

        @NotNull(message = "Limite total é obrigatório")
        @Positive(message = "Limite deve ser maior que zero")
        BigDecimal limiteTotal,

        @NotNull @Min(1) @Max(31)
        Short diaFechamento,

        @NotNull @Min(1) @Max(31)
        Short diaVencimento
) {}