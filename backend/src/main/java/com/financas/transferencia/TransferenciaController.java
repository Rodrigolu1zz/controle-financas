package com.financas.transferencia;

import com.financas.shared.UsuarioAutenticado;
//import com.financas.shared.UsuarioDev;
import com.financas.transferencia.dto.TransferenciaRequest;
import com.financas.transferencia.dto.TransferenciaResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transferencias")
public class TransferenciaController {

    private final TransferenciaService transferenciaService;

    public TransferenciaController(TransferenciaService transferenciaService) {
        this.transferenciaService = transferenciaService;
    }

    @GetMapping
    public List<TransferenciaResponse> listar() {
        return transferenciaService.listar(UsuarioAutenticado.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransferenciaResponse executar(@Valid @RequestBody TransferenciaRequest request) {
        return transferenciaService.executar(UsuarioAutenticado.id(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void estornar(@PathVariable UUID id) {
        transferenciaService.estornar(UsuarioAutenticado.id(), id);
    }
}