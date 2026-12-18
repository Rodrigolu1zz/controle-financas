package com.financas.cofrinho.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CofrinhoRequest(
        @NotBlank(message = "Nome do cofrinho é obrigatório")
        @Size(max = 100)
        String nome,

        @DecimalMin(value = "0.01", message = "Meta deve ser maior que zero")
        BigDecimal metaValor,

        LocalDate dataMeta
) {}