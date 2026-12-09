package com.financas.receita.dto;

import com.financas.movimentacao.dto.MovimentacaoResponse;
import com.financas.receita.Receita;
import com.financas.shared.StatusLancamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ReceitaResponse(
        UUID id,
        String descricao,
        String categoria,
        BigDecimal valorPrevisto,
        BigDecimal valorRecebido,
        BigDecimal valorRestante,
        LocalDate dataPrevista,
        StatusLancamento status,
        List<MovimentacaoResponse> recebimentos
) {
    public static ReceitaResponse de(Receita r, BigDecimal valorRecebido, List<MovimentacaoResponse> recebimentos) {
        BigDecimal restante = r.getValorPrevisto().subtract(valorRecebido).max(BigDecimal.ZERO);
        return new ReceitaResponse(
                r.getId(), r.getDescricao(), r.getCategoria(),
                r.getValorPrevisto(), valorRecebido, restante,
                r.getDataPrevista(), r.getStatus(), recebimentos
        );
    }
}