package com.financas.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardPrevisaoResponse(
        BigDecimal saldoAtual,
        BigDecimal saldoPrevistoFimMes,
        List<MesPrevisao> meses
) {
    public record MesPrevisao(
            String label,
            BigDecimal receitasPendentes,
            BigDecimal despesasAvulsasPendentes,
            BigDecimal faturasPendentes,
            BigDecimal saldoPrevisto
    ) {}
}