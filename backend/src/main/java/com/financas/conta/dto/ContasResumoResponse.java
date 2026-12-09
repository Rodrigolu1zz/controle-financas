package com.financas.conta.dto;

import java.math.BigDecimal;
import java.util.List;

public record ContasResumoResponse(
        BigDecimal saldoGeral,
        List<ContaResponse> contas
) {}