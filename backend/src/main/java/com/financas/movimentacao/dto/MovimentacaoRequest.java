package com.financas.movimentacao.dto;

import com.financas.movimentacao.TipoMovimentacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MovimentacaoRequest(
        @NotNull(message = "Conta é obrigatória")
        UUID contaId,

        @NotNull(message = "Tipo é obrigatório (ENTRADA ou SAIDA)")
        TipoMovimentacao tipo,

        @NotNull(message = "Valor é obrigatório")
        @Positive(message = "Valor deve ser maior que zero")
        BigDecimal valor,

        LocalDate data,

        @Size(max = 200)
        String descricao
) {}