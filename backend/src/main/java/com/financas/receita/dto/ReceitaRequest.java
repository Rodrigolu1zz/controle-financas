package com.financas.receita.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ReceitaRequest(
        @NotBlank(message = "Descrição é obrigatória")
        @Size(max = 200)
        String descricao,

        @NotBlank(message = "Categoria é obrigatória")
        @Size(max = 80)
        String categoria,

        @NotNull(message = "Valor previsto é obrigatório")
        @Positive(message = "Valor deve ser maior que zero")
        BigDecimal valorPrevisto,

        LocalDate dataPrevista,

        // Opcional: se informado, já credita o valor total nesta conta ao criar
        UUID contaIdRecebimentoImediato,

        // Opcional: se true, cria uma recorrência mensal a partir da dataPrevista
        Boolean recorrente,

        LocalDate dataFimRecorrencia
) {}