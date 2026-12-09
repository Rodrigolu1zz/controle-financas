package com.financas.despesa;

import com.financas.despesa.dto.DespesaRequest;
import com.financas.despesa.dto.DespesaResponse;
import com.financas.shared.LiquidacaoRequest;
import com.financas.shared.UsuarioAutenticado;
//import com.financas.shared.UsuarioDev;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/despesas")
public class DespesaController {

    private final DespesaService despesaService;

    public DespesaController(DespesaService despesaService) {
        this.despesaService = despesaService;
    }

    @GetMapping
    public List<DespesaResponse> listar() {
        return despesaService.listar(UsuarioAutenticado.id());
    }

    @GetMapping("/{id}")
    public DespesaResponse buscarPorId(@PathVariable UUID id) {
        return despesaService.buscarPorId(UsuarioAutenticado.id(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DespesaResponse criar(@Valid @RequestBody DespesaRequest request) {
        return despesaService.criar(UsuarioAutenticado.id(), request);
    }

    @PostMapping("/{id}/pagamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public DespesaResponse registrarPagamento(@PathVariable UUID id, @Valid @RequestBody LiquidacaoRequest request) {
        return despesaService.registrarPagamento(UsuarioAutenticado.id(), id, request);
    }

    @PatchMapping("/{id}/cancelar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable UUID id) {
        despesaService.cancelar(UsuarioAutenticado.id(), id);
    }
}