package com.financas.recorrencia;

import com.financas.recorrencia.dto.RecorrenciaRequest;
import com.financas.recorrencia.dto.RecorrenciaResponse;
import com.financas.shared.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/recorrencias")
public class RecorrenciaController {

    private final RecorrenciaService recorrenciaService;

    public RecorrenciaController(RecorrenciaService recorrenciaService) {
        this.recorrenciaService = recorrenciaService;
    }

    @GetMapping
    public List<RecorrenciaResponse> listar(@RequestParam(required = false) TipoRecorrencia tipo) {
        return recorrenciaService.listar(UsuarioAutenticado.id(), tipo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecorrenciaResponse criar(@Valid @RequestBody RecorrenciaRequest request) {
        return recorrenciaService.criar(UsuarioAutenticado.id(), request);
    }

    @PutMapping("/{id}")
    public RecorrenciaResponse atualizar(@PathVariable UUID id, @Valid @RequestBody RecorrenciaRequest request) {
        return recorrenciaService.atualizar(UsuarioAutenticado.id(), id, request);
    }

    @PatchMapping("/{id}/status")
    public RecorrenciaResponse alternarStatus(@PathVariable UUID id, @RequestParam boolean ativa) {
        return recorrenciaService.alternarStatus(UsuarioAutenticado.id(), id, ativa);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable UUID id) {
        recorrenciaService.excluir(UsuarioAutenticado.id(), id);
    }
}