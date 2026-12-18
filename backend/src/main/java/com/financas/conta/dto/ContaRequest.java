package com.financas.conta.dto;

import com.financas.conta.TipoConta;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ContaRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 100)
        String nome,

        @NotNull(message = "Tipo da conta é obrigatório")
        TipoConta tipo,

        BigDecimal saldoInicial,

        Boolean incluirNoSaldoGeral,

        @Size(max = 10)
        String codigoBanco,

        @Size(max = 20)
        String agencia,

        @Size(max = 30)
        String numeroConta
) {}