package com.financas.cofrinho;

import com.financas.cofrinho.dto.*;
import com.financas.shared.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class CofrinhoController {

    private final CofrinhoService cofrinhoService;

    public CofrinhoController(CofrinhoService cofrinhoService) {
        this.cofrinhoService = cofrinhoService;
    }

    @GetMapping("/contas/{contaId}/cofrinhos")
    public ContaDetalheResponse detalheConta(@PathVariable UUID contaId) {
        return cofrinhoService.obterDetalheConta(UsuarioAutenticado.id(), contaId);
    }

    @PostMapping("/contas/{contaId}/cofrinhos")
    @ResponseStatus(HttpStatus.CREATED)
    public CofrinhoResponse criar(@PathVariable UUID contaId, @Valid @RequestBody CofrinhoRequest request) {
        return cofrinhoService.criar(UsuarioAutenticado.id(), contaId, request);
    }

    @PutMapping("/cofrinhos/{id}")
    public CofrinhoResponse atualizar(@PathVariable UUID id, @Valid @RequestBody CofrinhoRequest request) {
        return cofrinhoService.atualizar(UsuarioAutenticado.id(), id, request);
    }

    @PostMapping("/cofrinhos/{id}/movimentacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public CofrinhoResponse movimentar(@PathVariable UUID id, @Valid @RequestBody MovimentacaoCofrinhoRequest request) {
        return cofrinhoService.movimentar(UsuarioAutenticado.id(), id, request);
    }

    @GetMapping("/cofrinhos/{id}/movimentacoes")
    public List<MovimentacaoCofrinhoResponse> listarHistorico(@PathVariable UUID id) {
        return cofrinhoService.listarHistorico(UsuarioAutenticado.id(), id);
    }

    @DeleteMapping("/cofrinhos/{id}/movimentacoes/{movId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void estornar(@PathVariable UUID id, @PathVariable UUID movId) {
        cofrinhoService.estornarMovimentacao(UsuarioAutenticado.id(), id, movId);
    }

    @PatchMapping("/cofrinhos/{id}/encerrar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void encerrar(@PathVariable UUID id) {
        cofrinhoService.encerrar(UsuarioAutenticado.id(), id);
    }
}