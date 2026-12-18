package com.financas.conta;

import com.financas.cofrinho.CofrinhoRepository;
import com.financas.cofrinho.TotalCofrinhoContaProjection;
import com.financas.conta.dto.ContaRequest;
import com.financas.conta.dto.ContaResponse;
import com.financas.conta.dto.ContasResumoResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ContaService {

    private final ContaRepository contaRepository;
    private final CofrinhoRepository cofrinhoRepository;

    public ContaService(ContaRepository contaRepository, CofrinhoRepository cofrinhoRepository) {
        this.contaRepository = contaRepository;
        this.cofrinhoRepository = cofrinhoRepository;
    }

    @Transactional(readOnly = true)
    public ContasResumoResponse listarComSaldos(UUID usuarioId) {
        List<Conta> contas = contaRepository.findByUsuarioIdAndAtivaTrueOrderByNomeAsc(usuarioId);

        Map<UUID, BigDecimal> saldosPorConta = contaRepository.buscarSaldosPorUsuario(usuarioId).stream()
                .collect(Collectors.toMap(SaldoContaProjection::getContaId, SaldoContaProjection::getSaldoAtual));

        Map<UUID, BigDecimal> cofrinhosPorConta = cofrinhoRepository.buscarTotaisPorConta(usuarioId).stream()
                .collect(Collectors.toMap(TotalCofrinhoContaProjection::getContaId, TotalCofrinhoContaProjection::getTotal));

        List<ContaResponse> itens = contas.stream()
                .map(c -> ContaResponse.de(
                        c,
                        saldosPorConta.getOrDefault(c.getId(), c.getSaldoInicial()),
                        cofrinhosPorConta.getOrDefault(c.getId(), BigDecimal.ZERO)
                ))
                .toList();

        BigDecimal saldoGeral = itens.stream()
                .filter(ContaResponse::incluirNoSaldoGeral)
                .map(ContaResponse::saldoAtual)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ContasResumoResponse(saldoGeral, itens);
    }

    @Transactional
    public ContaResponse criar(UUID usuarioId, ContaRequest req) {
        boolean incluir = req.incluirNoSaldoGeral() == null || req.incluirNoSaldoGeral();
        Conta conta = new Conta(usuarioId, req.nome().trim(), req.tipo(), req.saldoInicial(), incluir);
        conta.atualizarDadosBancarios(
                normalizarOpcional(req.codigoBanco()),
                normalizarOpcional(req.agencia()),
                normalizarOpcional(req.numeroConta())
        );
        Conta salva = contaRepository.save(conta);
        return ContaResponse.de(salva, salva.getSaldoInicial(), BigDecimal.ZERO);
    }

    @Transactional
    public ContaResponse atualizar(UUID usuarioId, UUID contaId, ContaRequest req) {
        Conta conta = contaRepository.findByIdAndUsuarioId(contaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));

        boolean incluir = req.incluirNoSaldoGeral() != null ? req.incluirNoSaldoGeral() : conta.isIncluirNoSaldoGeral();
        conta.atualizar(req.nome().trim(), req.tipo(), incluir);
        conta.atualizarDadosBancarios(
                normalizarOpcional(req.codigoBanco()),
                normalizarOpcional(req.agencia()),
                normalizarOpcional(req.numeroConta())
        );

        BigDecimal saldoAtual = contaRepository.buscarSaldosPorUsuario(usuarioId).stream()
                .filter(s -> s.getContaId().equals(contaId))
                .map(SaldoContaProjection::getSaldoAtual)
                .findFirst()
                .orElse(conta.getSaldoInicial());

        BigDecimal totalCofrinhos = cofrinhoRepository.somarCofrinhosDaConta(contaId);

        return ContaResponse.de(conta, saldoAtual, totalCofrinhos);
    }

    @Transactional
    public void arquivar(UUID usuarioId, UUID contaId) {
        Conta conta = contaRepository.findByIdAndUsuarioId(contaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));
        conta.arquivar();
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) return null;
        String limpo = valor.trim();
        return limpo.isEmpty() ? null : limpo;
    }
}