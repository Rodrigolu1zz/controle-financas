package com.financas.dashboard;

import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.conta.ContaService;
import com.financas.conta.dto.ContasResumoResponse;
import com.financas.dashboard.dto.DashboardResumoResponse;
import com.financas.dashboard.dto.DashboardResumoResponse.*;
import com.financas.despesa.Despesa;
import com.financas.despesa.DespesaRepository;
import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.MovimentacaoRepository;
import com.financas.movimentacao.TipoMovimentacao;
import com.financas.shared.StatusLancamento;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

    public DashboardService(
            ContaService contaService,
            ContaRepository contaRepository,
            MovimentacaoRepository movimentacaoRepository,
            DespesaRepository despesaRepository) {
        this.contaService = contaService;
        this.contaRepository = contaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.despesaRepository = despesaRepository;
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

        // Entradas e saídas do mês atual (ignorando transferências internas)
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

        // Evolução mensal do saldo (últimos N meses)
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

            String nomeMes = ym.getMonth().getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "");
            String label = Character.toUpperCase(nomeMes.charAt(0)) + nomeMes.substring(1);
            evolucao.add(new PontoMensal(label, saldoAteMes, entMes, saiMes));
        }

        // Gastos por categoria (despesas não canceladas do mês atual)
        List<Despesa> despesasMes = despesaRepository.findByUsuarioIdOrderByDataVencimentoDescCriadoEmDesc(usuarioId).stream()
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

        // 5 movimentações mais recentes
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
}