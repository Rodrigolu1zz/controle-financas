package com.financas.cofrinho.dto;

import com.financas.conta.dto.ContaResponse;

import java.util.List;

public record ContaDetalheResponse(
        ContaResponse conta,
        List<CofrinhoResponse> cofrinhos
) {}