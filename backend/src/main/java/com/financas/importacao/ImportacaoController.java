package com.financas.importacao;

import com.financas.importacao.dto.ImportacaoConfirmarRequest;
import com.financas.importacao.dto.ImportacaoPreviewResponse;
import com.financas.importacao.dto.ImportacaoResultadoResponse;
import com.financas.shared.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/importacoes")
public class ImportacaoController {

    private final ImportacaoService importacaoService;

    public ImportacaoController(ImportacaoService importacaoService) {
        this.importacaoService = importacaoService;
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportacaoPreviewResponse preview(
            @RequestParam("arquivo") MultipartFile arquivo,
            @RequestParam(value = "contaId", required = false) UUID contaId) {
        return importacaoService.gerarPreview(UsuarioAutenticado.id(), arquivo, contaId);
    }

    @PostMapping("/confirmar")
    public ImportacaoResultadoResponse confirmar(@Valid @RequestBody ImportacaoConfirmarRequest request) {
        return importacaoService.confirmar(UsuarioAutenticado.id(), request);
    }
}