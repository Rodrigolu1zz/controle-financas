package com.financas.recorrencia.dto;

import com.financas.recorrencia.TipoRecorrencia;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecorrenciaRequest(
        @NotNull(message = "Tipo é obrigatório")
        TipoRecorrencia tipo,

        @NotBlank(message = "Descrição é obrigatória")
        @Size(max = 200)
        String descricao,

        @NotBlank(message = "Categoria é obrigatória")
        @Size(max = 80)
        String categoria,

        @NotNull(message = "Valor é obrigatório")
        @Positive(message = "Valor deve ser maior que zero")
        BigDecimal valor,

        @NotNull(message = "Dia de vencimento é obrigatório")
        @Min(1) @Max(31)
        Short diaVencimento,

        @NotNull(message = "Data de início é obrigatória")
        LocalDate dataInicio,

        LocalDate dataFim
) {}