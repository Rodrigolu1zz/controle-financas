package com.financas.cartao;

import com.financas.cartao.dto.*;
import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.despesa.Despesa;
import com.financas.despesa.DespesaRepository;
import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.MovimentacaoRepository;
import com.financas.movimentacao.dto.MovimentacaoResponse;
import com.financas.shared.LiquidacaoRequest;
import com.financas.shared.RegraDeNegocioException;
import com.financas.shared.StatusLancamento;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class CartaoService {

    private final CartaoCreditoRepository cartaoRepository;
    private final FaturaRepository faturaRepository;
    private final DespesaRepository despesaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final ContaRepository contaRepository;

    public CartaoService(
            CartaoCreditoRepository cartaoRepository,
            FaturaRepository faturaRepository,
            DespesaRepository despesaRepository,
            MovimentacaoRepository movimentacaoRepository,
            ContaRepository contaRepository) {
        this.cartaoRepository = cartaoRepository;
        this.faturaRepository = faturaRepository;
        this.despesaRepository = despesaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.contaRepository = contaRepository;
    }

    @Transactional(readOnly = true)
    public List<CartaoResponse> listarCartoes(UUID usuarioId) {
        return cartaoRepository.findByUsuarioIdAndAtivoTrueOrderByNomeAsc(usuarioId).stream()
                .map(c -> CartaoResponse.de(c, calcularLimiteUsado(c.getId())))
                .toList();
    }

    @Transactional
    public CartaoResponse criarCartao(UUID usuarioId, CartaoRequest req) {
        CartaoCredito salvo = cartaoRepository.save(new CartaoCredito(
                usuarioId, req.nome().trim(), req.limiteTotal(), req.diaFechamento(), req.diaVencimento()));
        return CartaoResponse.de(salvo, BigDecimal.ZERO);
    }

    @Transactional
    public List<ItemFaturaResponse> lancarCompra(UUID usuarioId, UUID cartaoId, CompraCartaoRequest req) {
        CartaoCredito cartao = cartaoRepository.findByIdAndUsuarioId(cartaoId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Cartão não encontrado"));

        BigDecimal limiteDisponivel = cartao.getLimiteTotal().subtract(calcularLimiteUsado(cartaoId));
        if (req.valorTotal().compareTo(limiteDisponivel) > 0) {
            throw new RegraDeNegocioException("Limite insuficiente. Disponível: R$ " + limiteDisponivel);
        }

        short totalParcelas = req.totalParcelas() != null ? req.totalParcelas() : 1;
        LocalDate dataCompra = req.dataCompra() != null ? req.dataCompra() : LocalDate.now();

        // Se a compra ocorreu no dia do fechamento ou depois, entra na fatura do mês seguinte
        YearMonth mesInicial = dataCompra.getDayOfMonth() >= cartao.getDiaFechamento()
                ? YearMonth.from(dataCompra).plusMonths(1)
                : YearMonth.from(dataCompra);

        // Divisão exata sem perder centavos (diferença vai na 1ª parcela)
        BigDecimal valorBase = req.valorTotal().divide(BigDecimal.valueOf(totalParcelas), 2, RoundingMode.DOWN);
        BigDecimal diferenca = req.valorTotal().subtract(valorBase.multiply(BigDecimal.valueOf(totalParcelas)));

        List<ItemFaturaResponse> criados = new ArrayList<>();
        for (short i = 1; i <= totalParcelas; i++) {
            YearMonth mesFatura = mesInicial.plusMonths(i - 1);
            Fatura fatura = obterOuCriarFatura(cartao, mesFatura);

            BigDecimal valorParcela = (i == 1) ? valorBase.add(diferenca) : valorBase;
            String descParcela = totalParcelas > 1
                    ? req.descricao().trim() + " (" + i + "/" + totalParcelas + ")"
                    : req.descricao().trim();

            Despesa salva = despesaRepository.save(Despesa.deCartao(
                    usuarioId, fatura.getId(), descParcela, req.categoria().trim(),
                    valorParcela, fatura.getDataVencimento(), i, totalParcelas));

            criados.add(ItemFaturaResponse.de(salva));
        }

        return criados;
    }

    @Transactional(readOnly = true)
    public List<FaturaResponse> listarFaturas(UUID usuarioId, UUID cartaoId) {
        cartaoRepository.findByIdAndUsuarioId(cartaoId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Cartão não encontrado"));

        return faturaRepository.findByCartaoIdOrderByAnoReferenciaAscMesReferenciaAsc(cartaoId).stream()
                .map(f -> {
                    BigDecimal total = despesaRepository.somarValorPorFatura(f.getId(), StatusLancamento.CANCELADA);
                    BigDecimal pago = movimentacaoRepository.somarValorPorFatura(f.getId());
                    return FaturaResponse.de(f, total, pago, List.of(), List.of());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public FaturaResponse detalharFatura(UUID usuarioId, UUID faturaId) {
        Fatura fatura = buscarFaturaDoUsuario(usuarioId, faturaId);
        return montarDetalheFatura(fatura);
    }

    @Transactional
    public FaturaResponse pagarFatura(UUID usuarioId, UUID faturaId, LiquidacaoRequest req) {
        Fatura fatura = buscarFaturaDoUsuario(usuarioId, faturaId);

        Conta conta = contaRepository.findByIdAndUsuarioId(req.contaId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));
        if (!conta.isAtiva()) {
            throw new RegraDeNegocioException("Não é possível pagar fatura usando uma conta arquivada");
        }

        BigDecimal valorTotal = despesaRepository.somarValorPorFatura(faturaId, StatusLancamento.CANCELADA);
        BigDecimal valorPagoAtual = movimentacaoRepository.somarValorPorFatura(faturaId);
        BigDecimal restante = valorTotal.subtract(valorPagoAtual);

        if (restante.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraDeNegocioException("Esta fatura já está totalmente paga");
        }
        if (req.valor().compareTo(restante) > 0) {
            throw new RegraDeNegocioException("Valor informado excede o restante da fatura (R$ " + restante + ")");
        }

        String desc = req.descricao() != null
                ? req.descricao()
                : String.format("Pagamento Fatura %02d/%d", fatura.getMesReferencia(), fatura.getAnoReferencia());

        movimentacaoRepository.save(Movimentacao.deFatura(
                conta.getId(), req.valor(), req.data(), desc, fatura.getId()));

        fatura.atualizarStatusPorPagamento(valorTotal, valorPagoAtual.add(req.valor()));

        List<Despesa> despesasDaFatura = despesaRepository.findByFaturaIdOrderByCriadoEmDesc(faturaId);
        for (Despesa despesa : despesasDaFatura) {
            if (despesa.getStatus() == StatusLancamento.CANCELADA) continue;
            if (fatura.getStatus() == StatusFatura.PAGA) {
                despesa.marcarComoConcluida();
            } else if (fatura.getStatus() == StatusFatura.PARCIAL) {
                despesa.marcarComoParcial();
            }
        }

        return montarDetalheFatura(fatura);
    }

    private Fatura obterOuCriarFatura(CartaoCredito cartao, YearMonth ym) {
        short ano = (short) ym.getYear();
        short mes = (short) ym.getMonthValue();

        return faturaRepository.findByCartaoIdAndAnoReferenciaAndMesReferencia(cartao.getId(), ano, mes)
                .orElseGet(() -> {
                    LocalDate fechamento = ym.atDay(Math.min(cartao.getDiaFechamento(), ym.lengthOfMonth()));
                    YearMonth ymVenc = cartao.getDiaVencimento() < cartao.getDiaFechamento() ? ym.plusMonths(1) : ym;
                    LocalDate vencimento = ymVenc.atDay(Math.min(cartao.getDiaVencimento(), ymVenc.lengthOfMonth()));
                    return faturaRepository.save(new Fatura(cartao.getId(), mes, ano, fechamento, vencimento));
                });
    }

    private BigDecimal calcularLimiteUsado(UUID cartaoId) {
        List<UUID> faturaIds = faturaRepository.findByCartaoIdOrderByAnoReferenciaAscMesReferenciaAsc(cartaoId).stream()
                .map(Fatura::getId)
                .toList();
        if (faturaIds.isEmpty()) return BigDecimal.ZERO;

        BigDecimal totalCompras = despesaRepository.somarValorPorFaturas(faturaIds, StatusLancamento.CANCELADA);
        BigDecimal totalPago = movimentacaoRepository.somarValorPorFaturas(faturaIds);
        return totalCompras.subtract(totalPago).max(BigDecimal.ZERO);
    }

    private Fatura buscarFaturaDoUsuario(UUID usuarioId, UUID faturaId) {
        Fatura fatura = faturaRepository.findById(faturaId)
                .orElseThrow(() -> new EntityNotFoundException("Fatura não encontrada"));
        cartaoRepository.findByIdAndUsuarioId(fatura.getCartaoId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Fatura não encontrada"));
        return fatura;
    }

    private FaturaResponse montarDetalheFatura(Fatura fatura) {
        List<ItemFaturaResponse> itens = despesaRepository.findByFaturaIdOrderByCriadoEmDesc(fatura.getId()).stream()
                .map(ItemFaturaResponse::de)
                .toList();
        List<MovimentacaoResponse> pagamentos = movimentacaoRepository
                .findByFaturaIdOrderByDataDescCriadoEmDesc(fatura.getId()).stream()
                .map(MovimentacaoResponse::de)
                .toList();

        BigDecimal total = itens.stream().map(ItemFaturaResponse::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pago = pagamentos.stream().map(MovimentacaoResponse::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
        return FaturaResponse.de(fatura, total, pago, itens, pagamentos);
    }
}