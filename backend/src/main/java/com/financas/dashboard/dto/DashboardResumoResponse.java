package com.financas.dashboard.dto;

import com.financas.conta.dto.ContaResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DashboardResumoResponse(
        BigDecimal saldoGeral,
        BigDecimal entradasMes,
        BigDecimal saidasMes,
        BigDecimal resultadoMes,
        List<ContaResponse> contas,
        List<PontoMensal> evolucaoMensal,
        List<CategoriaResumo> gastosPorCategoria,
        List<MovimentacaoRecente> ultimasMovimentacoes
) {
    public record PontoMensal(String label, BigDecimal saldo, BigDecimal entradas, BigDecimal saidas) {}

    public record CategoriaResumo(String categoria, BigDecimal total, int percentual) {}

    public record MovimentacaoRecente(
            UUID id,
            String contaNome,
            String tipo,
            String origem,
            String descricao,
            BigDecimal valor,
            LocalDate data
    ) {}
}