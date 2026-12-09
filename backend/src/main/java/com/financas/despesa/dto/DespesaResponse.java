package com.financas.despesa.dto;

import com.financas.despesa.Despesa;
import com.financas.movimentacao.dto.MovimentacaoResponse;
import com.financas.shared.StatusLancamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DespesaResponse(
        UUID id,
        String descricao,
        String categoria,
        BigDecimal valorTotal,
        BigDecimal valorPago,
        BigDecimal valorRestante,
        LocalDate dataVencimento,
        StatusLancamento status,
        List<MovimentacaoResponse> pagamentos
) {
    public static DespesaResponse de(Despesa d, BigDecimal valorPago, List<MovimentacaoResponse> pagamentos) {
        BigDecimal restante = d.getValorTotal().subtract(valorPago).max(BigDecimal.ZERO);
        return new DespesaResponse(
                d.getId(), d.getDescricao(), d.getCategoria(),
                d.getValorTotal(), valorPago, restante,
                d.getDataVencimento(), d.getStatus(), pagamentos
        );
    }
}