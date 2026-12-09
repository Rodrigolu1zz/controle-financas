package com.financas.movimentacao;

import com.financas.movimentacao.dto.MovimentacaoRequest;
import com.financas.movimentacao.dto.MovimentacaoResponse;
import com.financas.shared.UsuarioAutenticado;
//import com.financas.shared.UsuarioDev;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/movimentacoes")
public class MovimentacaoController {

    private final MovimentacaoService movimentacaoService;

    public MovimentacaoController(MovimentacaoService movimentacaoService) {
        this.movimentacaoService = movimentacaoService;
    }

    @GetMapping
    public List<MovimentacaoResponse> listarExtrato(
            @RequestParam(required = false) UUID contaId,
            @RequestParam(required = false) TipoMovimentacao tipo,
            @RequestParam(required = false) LocalDate dataInicio,
            @RequestParam(required = false) LocalDate dataFim) {
        return movimentacaoService.listarExtrato(UsuarioAutenticado.id(), contaId, tipo, dataInicio, dataFim);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentacaoResponse registrarAvulsa(@Valid @RequestBody MovimentacaoRequest request) {
        return movimentacaoService.registrarAvulsa(UsuarioAutenticado.id(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void estornar(@PathVariable UUID id) {
        movimentacaoService.estornar(UsuarioAutenticado.id(), id);
    }
}