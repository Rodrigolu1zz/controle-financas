package com.financas.conta;

import com.financas.conta.dto.ContaRequest;
import com.financas.conta.dto.ContaResponse;
import com.financas.conta.dto.ContasResumoResponse;
import com.financas.shared.UsuarioAutenticado;
//import com.financas.shared.UsuarioDev;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/contas")
public class ContaController {

    private final ContaService contaService;

    public ContaController(ContaService contaService) {
        this.contaService = contaService;
    }

    @GetMapping
    public ContasResumoResponse listar() {
        return contaService.listarComSaldos(UsuarioAutenticado.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContaResponse criar(@Valid @RequestBody ContaRequest request) {
        return contaService.criar(UsuarioAutenticado.id(), request);
    }

    @PutMapping("/{id}")
    public ContaResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ContaRequest request) {
        return contaService.atualizar(UsuarioAutenticado.id(), id, request);
    }

    @PatchMapping("/{id}/arquivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void arquivar(@PathVariable UUID id) {
        contaService.arquivar(UsuarioAutenticado.id(), id);
    }
}