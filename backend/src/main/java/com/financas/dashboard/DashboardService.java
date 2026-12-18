package com.financas.dashboard;

import com.financas.cartao.CartaoCredito;
import com.financas.cartao.CartaoCreditoRepository;
import com.financas.cartao.Fatura;
import com.financas.cartao.FaturaRepository;
import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.conta.ContaService;
import com.financas.conta.dto.ContasResumoResponse;
import com.financas.dashboard.dto.DashboardInsightResponse;
import com.financas.dashboard.dto.DashboardPrevisaoResponse;
import com.financas.dashboard.dto.DashboardPrevisaoResponse.MesPrevisao;
import com.financas.dashboard.dto.DashboardResumoResponse;
import com.financas.dashboard.dto.DashboardResumoResponse.*;
import com.financas.despesa.Despesa;
import com.financas.despesa.DespesaRepository;
import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.MovimentacaoRepository;
import com.financas.movimentacao.TipoMovimentacao;
import com.financas.orcamento.OrcamentoService;
import com.financas.orcamento.StatusOrcamento;
import com.financas.orcamento.dto.OrcamentoAcompanhamentoResponse;
import com.financas.receita.Receita;
import com.financas.receita.ReceitaRepository;
import com.financas.recorrencia.RecorrenciaService;
import com.financas.recorrencia.TipoRecorrencia;
import com.financas.shared.StatusLancamento;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private static final Locale PT_BR = Locale.of("pt", "BR");

    private final ContaService contaService;
    private final ContaRepository contaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final DespesaRepository despesaRepository;
    private final ReceitaRepository receitaRepository;
    private final CartaoCreditoRepository cartaoRepository;
    private final FaturaRepository faturaRepository;
    private final RecorrenciaService recorrenciaService;
    private final OrcamentoService orcamentoService;

    public DashboardService(
            ContaService contaService,
            ContaRepository contaRepository,
            MovimentacaoRepository movimentacaoRepository,
            DespesaRepository despesaRepository,
            ReceitaRepository receitaRepository,
            CartaoCreditoRepository cartaoRepository,
            FaturaRepository faturaRepository,
            RecorrenciaService recorrenciaService,
            OrcamentoService orcamentoService) {
        this.contaService = contaService;
        this.contaRepository = contaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.despesaRepository = despesaRepository;
        this.receitaRepository = receitaRepository;
        this.cartaoRepository = cartaoRepository;
        this.faturaRepository = faturaRepository;
        this.recorrenciaService = recorrenciaService;
        this.orcamentoService = orcamentoService;
    }

    @Transactional(readOnly = true)
    public DashboardResumoResponse obterResumo(UUID usuarioId, int meses) {
        int qtdMeses = Math.max(3, Math.min(meses, 12));

        ContasResumoResponse contasResumo = contaService.listarComSaldos(usuarioId);
        List<Conta> contasAtivas = contaRepository.findByUsuarioIdAndAtivaTrueOrderByNomeAsc(usuarioId);

        Map<UUID, String> nomesPorConta = contasAtivas.stream()
                .collect(Collectors.toMap(Conta::getId, Conta::getNome));
        Set<UUID> contasNoSaldoGeral = contasAtivas.stream()
                .filter(Conta::isIncluirNoSaldoGeral)
                .map(Conta::getId)
                .collect(Collectors.toSet());

        List<UUID> todosIds = contasAtivas.stream().map(Conta::getId).toList();
        List<Movimentacao> todasMovs = todosIds.isEmpty()
                ? List.of()
                : movimentacaoRepository.findByContaIdInOrderByDataDescCriadoEmDesc(todosIds);

        YearMonth mesAtual = YearMonth.now();

        BigDecimal entradasMes = BigDecimal.ZERO;
        BigDecimal saidasMes = BigDecimal.ZERO;

        for (Movimentacao m : todasMovs) {
            if (m.getTransferenciaId() != null) continue;
            if (YearMonth.from(m.getData()).equals(mesAtual)) {
                if (m.getTipo() == TipoMovimentacao.ENTRADA) {
                    entradasMes = entradasMes.add(m.getValor());
                } else {
                    saidasMes = saidasMes.add(m.getValor());
                }
            }
        }

        BigDecimal saldoInicialGeral = contasAtivas.stream()
                .filter(Conta::isIncluirNoSaldoGeral)
                .map(Conta::getSaldoInicial)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PontoMensal> evolucao = new ArrayList<>();
        for (int i = qtdMeses - 1; i >= 0; i--) {
            YearMonth ym = mesAtual.minusMonths(i);
            LocalDate fimDoMes = ym.atEndOfMonth();

            BigDecimal saldoAteMes = saldoInicialGeral;
            BigDecimal entMes = BigDecimal.ZERO;
            BigDecimal saiMes = BigDecimal.ZERO;

            for (Movimentacao m : todasMovs) {
                if (!m.getData().isAfter(fimDoMes) && contasNoSaldoGeral.contains(m.getContaId())) {
                    saldoAteMes = m.getTipo() == TipoMovimentacao.ENTRADA
                            ? saldoAteMes.add(m.getValor())
                            : saldoAteMes.subtract(m.getValor());
                }
                if (m.getTransferenciaId() == null && YearMonth.from(m.getData()).equals(ym)) {
                    if (m.getTipo() == TipoMovimentacao.ENTRADA) entMes = entMes.add(m.getValor());
                    else saiMes = saiMes.add(m.getValor());
                }
            }

            evolucao.add(new PontoMensal(formatarMesCurto(ym), saldoAteMes, entMes, saiMes));
        }

        List<Despesa> despesasMes = despesaRepository.findByUsuarioIdOrderByDataVencimentoAscCriadoEmAsc(usuarioId).stream()
                .filter(d -> d.getStatus() != StatusLancamento.CANCELADA)
                .filter(d -> YearMonth.from(d.getDataVencimento()).equals(mesAtual))
                .toList();

        Map<String, BigDecimal> porCategoria = new HashMap<>();
        for (Despesa d : despesasMes) {
            porCategoria.merge(d.getCategoria(), d.getValorTotal(), BigDecimal::add);
        }

        BigDecimal totalCategorias = porCategoria.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        List<CategoriaResumo> categorias = porCategoria.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .map(e -> {
                    int pct = totalCategorias.compareTo(BigDecimal.ZERO) > 0
                            ? e.getValue().multiply(BigDecimal.valueOf(100))
                                    .divide(totalCategorias, 0, RoundingMode.HALF_UP).intValue()
                            : 0;
                    return new CategoriaResumo(e.getKey(), e.getValue(), pct);
                })
                .toList();

        List<MovimentacaoRecente> recentes = todasMovs.stream()
                .limit(5)
                .map(m -> new MovimentacaoRecente(
                        m.getId(),
                        nomesPorConta.getOrDefault(m.getContaId(), "Conta"),
                        m.getTipo().name(),
                        m.getOrigem(),
                        m.getDescricao() != null ? m.getDescricao() : m.getOrigem(),
                        m.getValor(),
                        m.getData()
                ))
                .toList();

        return new DashboardResumoResponse(
                contasResumo.saldoGeral(),
                entradasMes,
                saidasMes,
                entradasMes.subtract(saidasMes),
                contasResumo.contas(),
                evolucao,
                categorias,
                recentes
        );
    }

    @Transactional
    public DashboardPrevisaoResponse obterPrevisao(UUID usuarioId, int meses) {
        int qtdMeses = Math.max(1, Math.min(meses, 6));
        recorrenciaService.gerarOcorrenciasPendentes(usuarioId, TipoRecorrencia.DESPESA, null, null);
        recorrenciaService.gerarOcorrenciasPendentes(usuarioId, TipoRecorrencia.RECEITA, null, null);

        BigDecimal saldoAtual = contaService.listarComSaldos(usuarioId).saldoGeral();
        YearMonth mesAtual = YearMonth.now();

        List<Despesa> todasDespesas = despesaRepository.findByUsuarioIdOrderByDataVencimentoAscCriadoEmAsc(usuarioId);
        List<Receita> todasReceitas = receitaRepository.findByUsuarioIdOrderByDataPrevistaDescCriadoEmDesc(usuarioId);
        List<CartaoCredito> cartoes = cartaoRepository.findByUsuarioIdAndAtivoTrueOrderByNomeAsc(usuarioId);

        List<Fatura> todasFaturas = new ArrayList<>();
        for (CartaoCredito c : cartoes) {
            todasFaturas.addAll(faturaRepository.findByCartaoIdOrderByAnoReferenciaAscMesReferenciaAsc(c.getId()));
        }

        BigDecimal saldoAcumulado = saldoAtual;
        List<MesPrevisao> projecoes = new ArrayList<>();

        for (int i = 0; i < qtdMeses; i++) {
            YearMonth ym = mesAtual.plusMonths(i);

            BigDecimal receitasPend = BigDecimal.ZERO;
            for (Receita r : todasReceitas) {
                if (r.getStatus() != StatusLancamento.PENDENTE && r.getStatus() != StatusLancamento.PARCIAL) continue;
                if (!YearMonth.from(r.getDataPrevista()).equals(ym)) continue;
                BigDecimal recebido = movimentacaoRepository.somarValorPorReceita(r.getId());
                BigDecimal restante = r.getValorPrevisto().subtract(recebido).max(BigDecimal.ZERO);
                receitasPend = receitasPend.add(restante);
            }

            // Apenas despesas avulsas (faturaId == null) para não duplicar compras de cartão
            BigDecimal despesasAvulsasPend = BigDecimal.ZERO;
            for (Despesa d : todasDespesas) {
                if (d.getFaturaId() != null) continue;
                if (d.getStatus() != StatusLancamento.PENDENTE && d.getStatus() != StatusLancamento.PARCIAL) continue;
                if (!YearMonth.from(d.getDataVencimento()).equals(ym)) continue;
                BigDecimal pago = movimentacaoRepository.somarValorPorDespesa(d.getId());
                BigDecimal restante = d.getValorTotal().subtract(pago).max(BigDecimal.ZERO);
                despesasAvulsasPend = despesasAvulsasPend.add(restante);
            }

            BigDecimal faturasPend = BigDecimal.ZERO;
            for (Fatura f : todasFaturas) {
                if (!YearMonth.from(f.getDataVencimento()).equals(ym)) continue;
                BigDecimal totalFat = despesaRepository.somarValorPorFatura(f.getId(), StatusLancamento.CANCELADA);
                BigDecimal pagoFat = movimentacaoRepository.somarValorPorFatura(f.getId());
                BigDecimal restanteFat = totalFat.subtract(pagoFat).max(BigDecimal.ZERO);
                faturasPend = faturasPend.add(restanteFat);
            }

            saldoAcumulado = saldoAcumulado
                    .add(receitasPend)
                    .subtract(despesasAvulsasPend)
                    .subtract(faturasPend);

            projecoes.add(new MesPrevisao(
                    formatarMesCurto(ym) + "/" + ym.getYear(),
                    receitasPend,
                    despesasAvulsasPend,
                    faturasPend,
                    saldoAcumulado
            ));
        }

        BigDecimal previstoFimMes = projecoes.isEmpty() ? saldoAtual : projecoes.get(0).saldoPrevisto();
        return new DashboardPrevisaoResponse(saldoAtual, previstoFimMes, projecoes);
    }

    @Transactional
    public List<DashboardInsightResponse> gerarInsights(UUID usuarioId) {
        List<DashboardInsightResponse> insights = new ArrayList<>();
        YearMonth mesAtual = YearMonth.now();
        YearMonth mesAnterior = mesAtual.minusMonths(1);
        LocalDate hoje = LocalDate.now();

        List<Despesa> todasDespesas = despesaRepository.findByUsuarioIdOrderByDataVencimentoAscCriadoEmAsc(usuarioId);

        // 1. Orçamentos estourados ou em atenção
        List<OrcamentoAcompanhamentoResponse> orcamentos =
                orcamentoService.acompanhar(usuarioId, mesAtual.getYear(), mesAtual.getMonthValue());
        for (OrcamentoAcompanhamentoResponse o : orcamentos) {
            if (o.status() == StatusOrcamento.ESTOURADO) {
                insights.add(new DashboardInsightResponse(
                        "ALERTA",
                        "Orçamento estourado: " + o.categoria(),
                        "Você já atingiu " + o.percentual() + "% do teto mensal (" + formatarMoeda(o.valorGasto())
                                + " de " + formatarMoeda(o.valorLimite()) + ")."
                ));
                break;
            } else if (o.status() == StatusOrcamento.ATENCAO) {
                insights.add(new DashboardInsightResponse(
                        "ATENCAO",
                        "Atenção ao limite de " + o.categoria(),
                        "Consumo em " + o.percentual() + "% do orçamento. Restam " + formatarMoeda(o.valorDisponivel()) + "."
                ));
                break;
            }
        }

        // 2. Contas vencendo nos próximos 5 dias ou atrasadas (despesas avulsas)
        List<Despesa> proximas = todasDespesas.stream()
                .filter(d -> d.getFaturaId() == null)
                .filter(d -> d.getStatus() == StatusLancamento.PENDENTE || d.getStatus() == StatusLancamento.PARCIAL)
                .filter(d -> !d.getDataVencimento().isAfter(hoje.plusDays(5)))
                .toList();
        if (!proximas.isEmpty()) {
            long atrasadas = proximas.stream().filter(d -> d.getDataVencimento().isBefore(hoje)).count();
            BigDecimal somaProximas = proximas.stream()
                    .map(d -> d.getValorTotal().subtract(movimentacaoRepository.somarValorPorDespesa(d.getId())).max(BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (atrasadas > 0) {
                insights.add(new DashboardInsightResponse(
                        "ALERTA",
                        atrasadas + (atrasadas == 1 ? " conta vencida" : " contas vencidas"),
                        "Total pendente de " + formatarMoeda(somaProximas) + " em contas vencidas ou vencendo nos próximos 5 dias."
                ));
            } else {
                insights.add(new DashboardInsightResponse(
                        "ATENCAO",
                        proximas.size() + (proximas.size() == 1 ? " conta vence em breve" : " contas vencem em breve"),
                        "Separe " + formatarMoeda(somaProximas) + " para compromissos nos próximos 5 dias."
                ));
            }
        }

        // 3. Comparativo de gastos: mês atual vs mês anterior
        BigDecimal totalMesAtual = BigDecimal.ZERO;
        BigDecimal totalMesAnterior = BigDecimal.ZERO;
        Map<String, BigDecimal> porCatAtual = new HashMap<>();

        for (Despesa d : todasDespesas) {
            if (d.getStatus() == StatusLancamento.CANCELADA) continue;
            YearMonth ym = YearMonth.from(d.getDataVencimento());
            if (ym.equals(mesAtual)) {
                totalMesAtual = totalMesAtual.add(d.getValorTotal());
                porCatAtual.merge(d.getCategoria(), d.getValorTotal(), BigDecimal::add);
            } else if (ym.equals(mesAnterior)) {
                totalMesAnterior = totalMesAnterior.add(d.getValorTotal());
            }
        }

        if (totalMesAnterior.compareTo(BigDecimal.ZERO) > 0 && totalMesAtual.compareTo(BigDecimal.ZERO) > 0) {
            int variacao = totalMesAtual.subtract(totalMesAnterior)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(totalMesAnterior, 0, RoundingMode.HALF_UP)
                    .intValue();
            if (variacao <= -5) {
                insights.add(new DashboardInsightResponse(
                        "POSITIVO",
                        "Gastos " + Math.abs(variacao) + "% menores que no mês passado",
                        "Neste mês você soma " + formatarMoeda(totalMesAtual) + " contra " + formatarMoeda(totalMesAnterior) + " no mês anterior."
                ));
            } else if (variacao >= 15) {
                insights.add(new DashboardInsightResponse(
                        "ATENCAO",
                        "Gastos " + variacao + "% acima do mês passado",
                        "Total do mês está em " + formatarMoeda(totalMesAtual) + " frente a " + formatarMoeda(totalMesAnterior) + " no mês anterior."
                ));
            }
        }

        // 4. Maior categoria do mês
        if (!porCatAtual.isEmpty() && totalMesAtual.compareTo(BigDecimal.ZERO) > 0) {
            Map.Entry<String, BigDecimal> top = porCatAtual.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .orElseThrow();
            int pct = top.getValue().multiply(BigDecimal.valueOf(100))
                    .divide(totalMesAtual, 0, RoundingMode.HALF_UP).intValue();
            insights.add(new DashboardInsightResponse(
                    "INFO",
                    "Maior categoria: " + top.getKey(),
                    "Representa " + pct + "% das despesas do mês (" + formatarMoeda(top.getValue()) + ")."
            ));
        }

        // 5. Saúde do saldo previsto no fim do mês
        DashboardPrevisaoResponse previsao = obterPrevisao(usuarioId, 1);
        if (previsao.saldoPrevistoFimMes().compareTo(BigDecimal.ZERO) < 0) {
            insights.add(new DashboardInsightResponse(
                    "ALERTA",
                    "Saldo previsto negativo no fim do mês",
                    "Considerando pendências e faturas, a projeção fecha em " + formatarMoeda(previsao.saldoPrevistoFimMes()) + "."
            ));
        } else if (insights.size() < 3) {
            insights.add(new DashboardInsightResponse(
                    "POSITIVO",
                    "Fluxo do mês no azul",
                    "Sua projeção para o fim do mês fecha positiva em " + formatarMoeda(previsao.saldoPrevistoFimMes()) + "."
            ));
        }

        return insights.stream().limit(4).toList();
    }

    private String formatarMesCurto(YearMonth ym) {
        String nomeMes = ym.getMonth().getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "");
        return Character.toUpperCase(nomeMes.charAt(0)) + nomeMes.substring(1);
    }

    private String formatarMoeda(BigDecimal valor) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(PT_BR);
        return nf.format(valor);
    }
}