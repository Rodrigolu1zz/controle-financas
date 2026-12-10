package com.financas.cartao;

import com.financas.cartao.dto.*;
import com.financas.shared.LiquidacaoRequest;
import com.financas.shared.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class CartaoController {

    private final CartaoService cartaoService;

    public CartaoController(CartaoService cartaoService) {
        this.cartaoService = cartaoService;
    }

    @GetMapping("/cartoes")
    public List<CartaoResponse> listarCartoes() {
        return cartaoService.listarCartoes(UsuarioAutenticado.id());
    }

    @PostMapping("/cartoes")
    @ResponseStatus(HttpStatus.CREATED)
    public CartaoResponse criarCartao(@Valid @RequestBody CartaoRequest request) {
        return cartaoService.criarCartao(UsuarioAutenticado.id(), request);
    }

    @PostMapping("/cartoes/{id}/compras")
    @ResponseStatus(HttpStatus.CREATED)
    public List<ItemFaturaResponse> lancarCompra(@PathVariable UUID id, @Valid @RequestBody CompraCartaoRequest request) {
        return cartaoService.lancarCompra(UsuarioAutenticado.id(), id, request);
    }

    @GetMapping("/cartoes/{id}/faturas")
    public List<FaturaResponse> listarFaturas(@PathVariable UUID id) {
        return cartaoService.listarFaturas(UsuarioAutenticado.id(), id);
    }

    @GetMapping("/faturas/{faturaId}")
    public FaturaResponse detalharFatura(@PathVariable UUID faturaId) {
        return cartaoService.detalharFatura(UsuarioAutenticado.id(), faturaId);
    }

    @PostMapping("/faturas/{faturaId}/pagamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public FaturaResponse pagarFatura(@PathVariable UUID faturaId, @Valid @RequestBody LiquidacaoRequest request) {
        return cartaoService.pagarFatura(UsuarioAutenticado.id(), faturaId, request);
    }
}