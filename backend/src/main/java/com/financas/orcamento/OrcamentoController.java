package com.financas.orcamento;

import com.financas.orcamento.dto.OrcamentoAcompanhamentoResponse;
import com.financas.orcamento.dto.OrcamentoRequest;
import com.financas.shared.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orcamentos")
public class OrcamentoController {

    private final OrcamentoService orcamentoService;

    public OrcamentoController(OrcamentoService orcamentoService) {
        this.orcamentoService = orcamentoService;
    }

    @GetMapping("/acompanhamento")
    public List<OrcamentoAcompanhamentoResponse> acompanhar(
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) Integer mes) {
        return orcamentoService.acompanhar(UsuarioAutenticado.id(), ano, mes);
    }

    @PostMapping
    public OrcamentoAcompanhamentoResponse salvar(@Valid @RequestBody OrcamentoRequest request) {
        return orcamentoService.salvar(UsuarioAutenticado.id(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable UUID id) {
        orcamentoService.excluir(UsuarioAutenticado.id(), id);
    }
}