package com.financas.transferencia.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransferenciaRequest(
        @NotNull(message = "Conta de origem é obrigatória")
        UUID contaOrigemId,

        @NotNull(message = "Conta de destino é obrigatória")
        UUID contaDestinoId,

        @NotNull(message = "Valor é obrigatório")
        @Positive(message = "Valor deve ser maior que zero")
        BigDecimal valor,

        LocalDate data,

        @Size(max = 200)
        String descricao
) {}