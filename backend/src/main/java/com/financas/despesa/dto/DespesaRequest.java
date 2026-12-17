package com.financas.despesa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DespesaRequest(
        @NotBlank(message = "Descrição é obrigatória")
        @Size(max = 200)
        String descricao,

        @NotBlank(message = "Categoria é obrigatória")
        @Size(max = 80)
        String categoria,

        @NotNull(message = "Valor total é obrigatório")
        @Positive(message = "Valor deve ser maior que zero")
        BigDecimal valorTotal,

        LocalDate dataVencimento,

        // Opcional: se informado, já quita o valor total nesta conta ao criar
        UUID contaIdPagamentoImediato,

        // Opcional: se true, cria uma recorrência mensal a partir da dataVencimento
        Boolean recorrente,

        LocalDate dataFimRecorrencia
) {}