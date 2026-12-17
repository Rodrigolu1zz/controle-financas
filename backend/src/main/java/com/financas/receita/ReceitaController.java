package com.financas.receita;

import com.financas.receita.dto.ReceitaRequest;
import com.financas.receita.dto.ReceitaResponse;
import com.financas.shared.LiquidacaoRequest;
import com.financas.shared.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/receitas")
public class ReceitaController {

    private final ReceitaService receitaService;

    public ReceitaController(ReceitaService receitaService) {
        this.receitaService = receitaService;
    }

    @GetMapping
    public List<ReceitaResponse> listar(
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) Integer mes,
            @RequestParam(required = false) String categoria) {
        return receitaService.listar(UsuarioAutenticado.id(), ano, mes, categoria);
    }

    @GetMapping("/{id}")
    public ReceitaResponse buscarPorId(@PathVariable UUID id) {
        return receitaService.buscarPorId(UsuarioAutenticado.id(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReceitaResponse criar(@Valid @RequestBody ReceitaRequest request) {
        return receitaService.criar(UsuarioAutenticado.id(), request);
    }

    @PutMapping("/{id}")
    public ReceitaResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ReceitaRequest request) {
        return receitaService.atualizar(UsuarioAutenticado.id(), id, request);
    }

    @PostMapping("/{id}/recebimentos")
    @ResponseStatus(HttpStatus.CREATED)
    public ReceitaResponse registrarRecebimento(@PathVariable UUID id, @Valid @RequestBody LiquidacaoRequest request) {
        return receitaService.registrarRecebimento(UsuarioAutenticado.id(), id, request);
    }

    @PatchMapping("/{id}/cancelar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable UUID id) {
        receitaService.cancelar(UsuarioAutenticado.id(), id);
    }
}