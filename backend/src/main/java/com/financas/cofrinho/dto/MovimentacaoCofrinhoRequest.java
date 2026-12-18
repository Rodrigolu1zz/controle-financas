package com.financas.cofrinho.dto;

import com.financas.cofrinho.TipoMovimentacaoCofrinho;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MovimentacaoCofrinhoRequest(
        @NotNull(message = "Tipo da movimentação é obrigatório")
        TipoMovimentacaoCofrinho tipo,

        @NotNull(message = "Valor é obrigatório")
        @DecimalMin(value = "0.01", message = "Valor deve ser maior que zero")
        BigDecimal valor,

        LocalDate data,

        @Size(max = 200)
        String observacao
) {}