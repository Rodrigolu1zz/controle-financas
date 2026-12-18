package com.financas.orcamento;

import com.financas.despesa.Despesa;
import com.financas.despesa.DespesaRepository;
import com.financas.orcamento.dto.OrcamentoAcompanhamentoResponse;
import com.financas.orcamento.dto.OrcamentoRequest;
import com.financas.recorrencia.RecorrenciaService;
import com.financas.recorrencia.TipoRecorrencia;
import com.financas.shared.StatusLancamento;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrcamentoService {

    private final OrcamentoRepository orcamentoRepository;
    private final DespesaRepository despesaRepository;
    private final RecorrenciaService recorrenciaService;

    public OrcamentoService(
            OrcamentoRepository orcamentoRepository,
            DespesaRepository despesaRepository,
            RecorrenciaService recorrenciaService) {
        this.orcamentoRepository = orcamentoRepository;
        this.despesaRepository = despesaRepository;
        this.recorrenciaService = recorrenciaService;
    }

    @Transactional
    public List<OrcamentoAcompanhamentoResponse> acompanhar(UUID usuarioId, Integer ano, Integer mes) {
        YearMonth ym = (ano != null && mes != null && mes >= 1 && mes <= 12)
                ? YearMonth.of(ano, mes)
                : YearMonth.now();

        recorrenciaService.gerarOcorrenciasPendentes(usuarioId, TipoRecorrencia.DESPESA, ym.getYear(), ym.getMonthValue());

        List<Orcamento> orcamentos = orcamentoRepository.findByUsuarioIdOrderByCategoriaAsc(usuarioId);
        if (orcamentos.isEmpty()) {
            return List.of();
        }

        Map<String, BigDecimal> gastosPorCategoria = new HashMap<>();
        List<Despesa> despesas = despesaRepository.findByUsuarioIdOrderByDataVencimentoAscCriadoEmAsc(usuarioId);
        for (Despesa d : despesas) {
            if (d.getStatus() == StatusLancamento.CANCELADA) continue;
            if (d.getDataVencimento().getYear() != ym.getYear()
                    || d.getDataVencimento().getMonthValue() != ym.getMonthValue()) {
                continue;
            }
            String chave = d.getCategoria().trim().toLowerCase();
            gastosPorCategoria.merge(chave, d.getValorTotal(), BigDecimal::add);
        }

        return orcamentos.stream()
                .map(o -> montarAcompanhamento(o, gastosPorCategoria.getOrDefault(o.getCategoria().trim().toLowerCase(), BigDecimal.ZERO)))
                .sorted(Comparator.comparingInt(OrcamentoAcompanhamentoResponse::percentual).reversed()
                        .thenComparing(OrcamentoAcompanhamentoResponse::categoria, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional
    public OrcamentoAcompanhamentoResponse salvar(UUID usuarioId, OrcamentoRequest req) {
        String catLimpa = req.categoria().trim();

        Orcamento orc = orcamentoRepository.findByUsuarioIdAndCategoriaIgnoreCase(usuarioId, catLimpa)
                .map(existente -> {
                    existente.atualizarLimite(req.valorLimite());
                    return existente;
                })
                .orElseGet(() -> orcamentoRepository.save(new Orcamento(usuarioId, catLimpa, req.valorLimite())));

        YearMonth atual = YearMonth.now();
        BigDecimal gastoAtual = despesaRepository.findByUsuarioIdOrderByDataVencimentoAscCriadoEmAsc(usuarioId).stream()
                .filter(d -> d.getStatus() != StatusLancamento.CANCELADA)
                .filter(d -> d.getDataVencimento().getYear() == atual.getYear()
                        && d.getDataVencimento().getMonthValue() == atual.getMonthValue())
                .filter(d -> d.getCategoria().trim().equalsIgnoreCase(catLimpa))
                .map(Despesa::getValorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return montarAcompanhamento(orc, gastoAtual);
    }

    @Transactional
    public void excluir(UUID usuarioId, UUID id) {
        Orcamento orc = orcamentoRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Orçamento não encontrado"));
        orcamentoRepository.delete(orc);
    }

    private OrcamentoAcompanhamentoResponse montarAcompanhamento(Orcamento o, BigDecimal gasto) {
        BigDecimal limite = o.getValorLimite();
        BigDecimal disponivel = limite.subtract(gasto);
        int percentual = limite.compareTo(BigDecimal.ZERO) > 0
                ? gasto.multiply(BigDecimal.valueOf(100)).divide(limite, 0, RoundingMode.HALF_UP).intValue()
                : 0;

        StatusOrcamento status;
        if (gasto.compareTo(limite) >= 0) {
            status = StatusOrcamento.ESTOURADO;
        } else if (percentual >= 80) {
            status = StatusOrcamento.ATENCAO;
        } else {
            status = StatusOrcamento.OK;
        }

        return new OrcamentoAcompanhamentoResponse(
                o.getId(),
                o.getCategoria(),
                limite,
                gasto,
                disponivel,
                percentual,
                status
        );
    }
}