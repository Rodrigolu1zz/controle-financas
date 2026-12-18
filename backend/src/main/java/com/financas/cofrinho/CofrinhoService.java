package com.financas.cofrinho;

import com.financas.cofrinho.dto.*;
import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.conta.SaldoContaProjection;
import com.financas.conta.dto.ContaResponse;
import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.MovimentacaoRepository;
import com.financas.movimentacao.TipoMovimentacao;
import com.financas.shared.RegraDeNegocioException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CofrinhoService {

    private final CofrinhoRepository cofrinhoRepository;
    private final MovimentacaoCofrinhoRepository movCofrinhoRepository;
    private final ContaRepository contaRepository;
    private final MovimentacaoRepository movimentacaoRepository;

    public CofrinhoService(
            CofrinhoRepository cofrinhoRepository,
            MovimentacaoCofrinhoRepository movCofrinhoRepository,
            ContaRepository contaRepository,
            MovimentacaoRepository movimentacaoRepository) {
        this.cofrinhoRepository = cofrinhoRepository;
        this.movCofrinhoRepository = movCofrinhoRepository;
        this.contaRepository = contaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
    }

    @Transactional(readOnly = true)
    public ContaDetalheResponse obterDetalheConta(UUID usuarioId, UUID contaId) {
        Conta conta = contaRepository.findByIdAndUsuarioId(contaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));

        BigDecimal saldoAtual = buscarSaldoAtualConta(usuarioId, conta);
        List<Cofrinho> lista = cofrinhoRepository.findByContaIdAndUsuarioIdAndAtivoTrueOrderByNomeAsc(contaId, usuarioId);

        Map<UUID, BigDecimal> saldos = cofrinhoRepository.buscarSaldosDaConta(contaId, usuarioId).stream()
                .collect(Collectors.toMap(SaldoCofrinhoProjection::getCofrinhoId, SaldoCofrinhoProjection::getSaldo));

        List<CofrinhoResponse> cofrinhos = lista.stream()
                .map(c -> CofrinhoResponse.de(c, saldos.getOrDefault(c.getId(), BigDecimal.ZERO)))
                .toList();

        BigDecimal totalCofrinhos = cofrinhos.stream()
                .map(CofrinhoResponse::saldoAtual)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ContaDetalheResponse(
                ContaResponse.de(conta, saldoAtual, totalCofrinhos),
                cofrinhos
        );
    }

    @Transactional
    public CofrinhoResponse criar(UUID usuarioId, UUID contaId, CofrinhoRequest req) {
        contaRepository.findByIdAndUsuarioId(contaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));

        Cofrinho salvo = cofrinhoRepository.save(new Cofrinho(
                usuarioId,
                contaId,
                req.nome().trim(),
                req.metaValor(),
                req.dataMeta()
        ));

        return CofrinhoResponse.de(salvo, BigDecimal.ZERO);
    }

    @Transactional
    public CofrinhoResponse atualizar(UUID usuarioId, UUID cofrinhoId, CofrinhoRequest req) {
        Cofrinho cofrinho = buscarCofrinhoAtivo(usuarioId, cofrinhoId);
        cofrinho.atualizar(req.nome().trim(), req.metaValor(), req.dataMeta());
        BigDecimal saldo = cofrinhoRepository.calcularSaldoCofrinho(cofrinhoId);
        return CofrinhoResponse.de(cofrinho, saldo);
    }

    @Transactional
    public CofrinhoResponse movimentar(UUID usuarioId, UUID cofrinhoId, MovimentacaoCofrinhoRequest req) {
        Cofrinho cofrinho = buscarCofrinhoAtivo(usuarioId, cofrinhoId);
        Conta conta = contaRepository.findByIdAndUsuarioId(cofrinho.getContaId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));

        BigDecimal saldoCofrinho = cofrinhoRepository.calcularSaldoCofrinho(cofrinhoId);
        BigDecimal saldoAtualConta = buscarSaldoAtualConta(usuarioId, conta);
        BigDecimal totalCofrinhos = cofrinhoRepository.somarCofrinhosDaConta(conta.getId());
        BigDecimal saldoLivre = saldoAtualConta.subtract(totalCofrinhos);

        LocalDate data = req.data() != null ? req.data() : LocalDate.now();
        String obs = req.observacao() != null && !req.observacao().isBlank() ? req.observacao().trim() : null;
        UUID movimentacaoVinculadaId = null;

        if (req.tipo() == TipoMovimentacaoCofrinho.DEPOSITO) {
            if (req.valor().compareTo(saldoLivre) > 0) {
                throw new RegraDeNegocioException(
                        "Saldo livre insuficiente na conta. Disponível para guardar: R$ " + saldoLivre
                );
            }
        } else if (req.tipo() == TipoMovimentacaoCofrinho.RESGATE) {
            if (req.valor().compareTo(saldoCofrinho) > 0) {
                throw new RegraDeNegocioException(
                        "Saldo insuficiente no cofrinho. Disponível para resgate: R$ " + saldoCofrinho
                );
            }
        } else if (req.tipo() == TipoMovimentacaoCofrinho.RENDIMENTO) {
            String descMov = "Rendimento cofrinho: " + cofrinho.getNome();
            Movimentacao movConta = movimentacaoRepository.save(
                    Movimentacao.avulsa(conta.getId(), TipoMovimentacao.ENTRADA, req.valor(), data, descMov)
            );
            movimentacaoVinculadaId = movConta.getId();
        }

        movCofrinhoRepository.save(new MovimentacaoCofrinho(
                cofrinho.getId(),
                req.tipo(),
                req.valor(),
                data,
                obs,
                movimentacaoVinculadaId
        ));

        BigDecimal novoSaldo = cofrinhoRepository.calcularSaldoCofrinho(cofrinhoId);
        return CofrinhoResponse.de(cofrinho, novoSaldo);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoCofrinhoResponse> listarHistorico(UUID usuarioId, UUID cofrinhoId) {
        cofrinhoRepository.findByIdAndUsuarioId(cofrinhoId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Cofrinho não encontrado"));

        return movCofrinhoRepository.findByCofrinhoIdOrderByDataDescCriadoEmDesc(cofrinhoId).stream()
                .map(MovimentacaoCofrinhoResponse::de)
                .toList();
    }

    @Transactional
    public void estornarMovimentacao(UUID usuarioId, UUID cofrinhoId, UUID movId) {
        buscarCofrinhoAtivo(usuarioId, cofrinhoId);

        MovimentacaoCofrinho mov = movCofrinhoRepository.findByIdAndCofrinhoId(movId, cofrinhoId)
                .orElseThrow(() -> new EntityNotFoundException("Movimentação do cofrinho não encontrada"));

        BigDecimal saldoAtual = cofrinhoRepository.calcularSaldoCofrinho(cofrinhoId);
        if (mov.getTipo() != TipoMovimentacaoCofrinho.RESGATE && saldoAtual.compareTo(mov.getValor()) < 0) {
            throw new RegraDeNegocioException("Não é possível estornar: o cofrinho ficaria com saldo negativo.");
        }

        UUID movContaId = mov.getMovimentacaoId();
        movCofrinhoRepository.delete(mov);

        if (movContaId != null) {
            movimentacaoRepository.deleteById(movContaId);
        }
    }

    @Transactional
    public void encerrar(UUID usuarioId, UUID cofrinhoId) {
        Cofrinho cofrinho = buscarCofrinhoAtivo(usuarioId, cofrinhoId);
        BigDecimal saldoAtual = cofrinhoRepository.calcularSaldoCofrinho(cofrinhoId);

        if (saldoAtual.compareTo(BigDecimal.ZERO) > 0) {
            movCofrinhoRepository.save(new MovimentacaoCofrinho(
                    cofrinho.getId(),
                    TipoMovimentacaoCofrinho.RESGATE,
                    saldoAtual,
                    LocalDate.now(),
                    "Resgate automático ao encerrar cofrinho",
                    null
            ));
        }
        cofrinho.encerrar();
    }

    private Cofrinho buscarCofrinhoAtivo(UUID usuarioId, UUID cofrinhoId) {
        Cofrinho cofrinho = cofrinhoRepository.findByIdAndUsuarioId(cofrinhoId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Cofrinho não encontrado"));
        if (!cofrinho.isAtivo()) {
            throw new RegraDeNegocioException("Este cofrinho já foi encerrado.");
        }
        return cofrinho;
    }

    private BigDecimal buscarSaldoAtualConta(UUID usuarioId, Conta conta) {
        return contaRepository.buscarSaldosPorUsuario(usuarioId).stream()
                .filter(s -> s.getContaId().equals(conta.getId()))
                .map(SaldoContaProjection::getSaldoAtual)
                .findFirst()
                .orElse(conta.getSaldoInicial());
    }
}