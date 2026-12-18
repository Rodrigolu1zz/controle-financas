package com.financas.importacao.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ImportacaoConfirmarRequest(
        @NotNull(message = "Conta é obrigatória")
        UUID contaId,

        @NotEmpty(message = "Selecione ao menos um lançamento para importar")
        List<@Valid ImportacaoConfirmarItemRequest> itens
) {}