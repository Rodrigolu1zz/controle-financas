package com.financas.orcamento.dto;

import com.financas.orcamento.StatusOrcamento;

import java.math.BigDecimal;
import java.util.UUID;

public record OrcamentoAcompanhamentoResponse(
        UUID id,
        String categoria,
        BigDecimal valorLimite,
        BigDecimal valorGasto,
        BigDecimal valorDisponivel,
        int percentual,
        StatusOrcamento status
) {}