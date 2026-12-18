package com.financas.importacao.dto;

import java.util.List;
import java.util.UUID;

public record ImportacaoPreviewResponse(
        String formato,
        String bancoDetectado,
        String agenciaDetectada,
        String contaDetectada,
        UUID contaSugeridaId,
        int totalItens,
        int totalDuplicados,
        List<ImportacaoPreviewItem> itens
) {}