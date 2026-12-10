package com.financas.cartao.dto;

import com.financas.cartao.Fatura;
import com.financas.cartao.StatusFatura;
import com.financas.movimentacao.dto.MovimentacaoResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record FaturaResponse(
        UUID id,
        UUID cartaoId,
        Short mesReferencia,
        Short anoReferencia,
        LocalDate dataFechamento,
        LocalDate dataVencimento,
        StatusFatura status,
        BigDecimal valorTotal,
        BigDecimal valorPago,
        BigDecimal valorRestante,
        List<ItemFaturaResponse> itens,
        List<MovimentacaoResponse> pagamentos
) {
    public static FaturaResponse de(
            Fatura f, BigDecimal total, BigDecimal pago,
            List<ItemFaturaResponse> itens, List<MovimentacaoResponse> pagamentos) {
        BigDecimal restante = total.subtract(pago).max(BigDecimal.ZERO);
        return new FaturaResponse(
                f.getId(), f.getCartaoId(), f.getMesReferencia(), f.getAnoReferencia(),
                f.getDataFechamento(), f.getDataVencimento(), f.getStatus(),
                total, pago, restante, itens, pagamentos
        );
    }
}