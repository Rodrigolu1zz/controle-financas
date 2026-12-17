package com.financas.recorrencia;

import com.financas.despesa.Despesa;
import com.financas.despesa.DespesaRepository;
import com.financas.receita.Receita;
import com.financas.receita.ReceitaRepository;
import com.financas.recorrencia.dto.RecorrenciaRequest;
import com.financas.recorrencia.dto.RecorrenciaResponse;
import com.financas.shared.RegraDeNegocioException;
import com.financas.shared.StatusLancamento;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class RecorrenciaService {

    private final RecorrenciaRepository recorrenciaRepository;
    private final DespesaRepository despesaRepository;
    private final ReceitaRepository receitaRepository;

    public RecorrenciaService(
            RecorrenciaRepository recorrenciaRepository,
            DespesaRepository despesaRepository,
            ReceitaRepository receitaRepository) {
        this.recorrenciaRepository = recorrenciaRepository;
        this.despesaRepository = despesaRepository;
        this.receitaRepository = receitaRepository;
    }

    @Transactional(readOnly = true)
    public List<RecorrenciaResponse> listar(UUID usuarioId, TipoRecorrencia tipo) {
        List<Recorrencia> lista = (tipo != null)
                ? recorrenciaRepository.findByUsuarioIdAndTipoOrderByAtivaDescDescricaoAsc(usuarioId, tipo)
                : recorrenciaRepository.findByUsuarioIdOrderByAtivaDescDescricaoAsc(usuarioId);
        return lista.stream().map(RecorrenciaResponse::de).toList();
    }

    @Transactional
    public RecorrenciaResponse criar(UUID usuarioId, RecorrenciaRequest req) {
        validarDatas(req.dataInicio(), req.dataFim());

        Recorrencia salva = recorrenciaRepository.save(new Recorrencia(
                usuarioId,
                req.tipo(),
                req.descricao().trim(),
                req.categoria().trim(),
                req.valor(),
                req.diaVencimento(),
                req.dataInicio(),
                req.dataFim()
        ));

        gerarOcorrenciasPendentes(usuarioId, salva.getTipo(), null, null);
        return RecorrenciaResponse.de(salva);
    }

    @Transactional
    public Recorrencia criarSemGerar(
            UUID usuarioId,
            TipoRecorrencia tipo,
            String descricao,
            String categoria,
            BigDecimal valor,
            LocalDate dataInicio,
            LocalDate dataFim) {
        validarDatas(dataInicio, dataFim);
        return recorrenciaRepository.save(new Recorrencia(
                usuarioId,
                tipo,
                descricao.trim(),
                categoria.trim(),
                valor,
                (short) dataInicio.getDayOfMonth(),
                dataInicio,
                dataFim
        ));
    }

    @Transactional
    public RecorrenciaResponse atualizar(UUID usuarioId, UUID id, RecorrenciaRequest req) {
        Recorrencia rec = recorrenciaRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Recorrência não encontrada"));

        validarDatas(rec.getDataInicio(), req.dataFim());

        rec.atualizar(
                req.descricao().trim(),
                req.categoria().trim(),
                req.valor(),
                req.diaVencimento(),
                req.dataFim()
        );

        // Atualiza ocorrências futuras ainda PENDENTES sem alterar o histórico já pago/recebido
        LocalDate hoje = LocalDate.now();
        if (rec.getTipo() == TipoRecorrencia.DESPESA) {
            List<Despesa> futuras = despesaRepository
                    .findByRecorrenciaIdAndStatusAndDataVencimentoGreaterThanEqual(rec.getId(), StatusLancamento.PENDENTE, hoje);
            for (Despesa d : futuras) {
                YearMonth ym = YearMonth.of(d.getDataVencimento().getYear(), d.getDataVencimento().getMonthValue());
                LocalDate novaData = ym.atDay(Math.min(rec.getDiaVencimento(), ym.lengthOfMonth()));
                d.atualizar(rec.getDescricao(), rec.getCategoria(), rec.getValor(), novaData);
            }
        } else {
            List<Receita> futuras = receitaRepository
                    .findByRecorrenciaIdAndStatusAndDataPrevistaGreaterThanEqual(rec.getId(), StatusLancamento.PENDENTE, hoje);
            for (Receita r : futuras) {
                YearMonth ym = YearMonth.of(r.getDataPrevista().getYear(), r.getDataPrevista().getMonthValue());
                LocalDate novaData = ym.atDay(Math.min(rec.getDiaVencimento(), ym.lengthOfMonth()));
                r.atualizar(rec.getDescricao(), rec.getCategoria(), rec.getValor(), novaData);
            }
        }

        return RecorrenciaResponse.de(rec);
    }

    @Transactional
    public RecorrenciaResponse alternarStatus(UUID usuarioId, UUID id, boolean ativa) {
        Recorrencia rec = recorrenciaRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Recorrência não encontrada"));
        rec.definirAtiva(ativa);
        if (ativa) {
            gerarOcorrenciasPendentes(usuarioId, rec.getTipo(), null, null);
        }
        return RecorrenciaResponse.de(rec);
    }

    @Transactional
    public void excluir(UUID usuarioId, UUID id) {
        Recorrencia rec = recorrenciaRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Recorrência não encontrada"));
        recorrenciaRepository.delete(rec);
    }

    @Transactional
    public void gerarOcorrenciasPendentes(UUID usuarioId, TipoRecorrencia tipo, Integer anoAlvo, Integer mesAlvo) {
        List<Recorrencia> ativas = recorrenciaRepository.findByUsuarioIdAndTipoAndAtivaTrue(usuarioId, tipo);
        if (ativas.isEmpty()) return;

        YearMonth atual = YearMonth.now();
        Set<YearMonth> competencias = new LinkedHashSet<>();
        competencias.add(atual);
        competencias.add(atual.plusMonths(1));
        competencias.add(atual.plusMonths(2));

        if (anoAlvo != null && mesAlvo != null && mesAlvo >= 1 && mesAlvo <= 12) {
            YearMonth alvo = YearMonth.of(anoAlvo, mesAlvo);
            if (!alvo.isAfter(atual.plusMonths(12))) {
                competencias.add(alvo);
            }
        }

        for (Recorrencia rec : ativas) {
            YearMonth ymInicio = YearMonth.from(rec.getDataInicio());
            YearMonth ymFim = rec.getDataFim() != null ? YearMonth.from(rec.getDataFim()) : null;

            for (YearMonth ym : competencias) {
                if (ym.isBefore(ymInicio)) continue;
                if (ymFim != null && ym.isAfter(ymFim)) continue;

                short ano = (short) ym.getYear();
                short mes = (short) ym.getMonthValue();
                LocalDate dataLancamento = ym.atDay(Math.min(rec.getDiaVencimento(), ym.lengthOfMonth()));

                if (tipo == TipoRecorrencia.DESPESA) {
                    if (!despesaRepository.existsByRecorrenciaIdAndCompetenciaAnoAndCompetenciaMes(rec.getId(), ano, mes)) {
                        despesaRepository.save(Despesa.deRecorrencia(
                                usuarioId, rec.getId(), rec.getDescricao(), rec.getCategoria(),
                                rec.getValor(), dataLancamento, ano, mes));
                    }
                } else {
                    if (!receitaRepository.existsByRecorrenciaIdAndCompetenciaAnoAndCompetenciaMes(rec.getId(), ano, mes)) {
                        receitaRepository.save(Receita.deRecorrencia(
                                usuarioId, rec.getId(), rec.getDescricao(), rec.getCategoria(),
                                rec.getValor(), dataLancamento, ano, mes));
                    }
                }
            }
        }
    }

    private void validarDatas(LocalDate inicio, LocalDate fim) {
        if (fim != null && fim.isBefore(inicio)) {
            throw new RegraDeNegocioException("A data final da recorrência não pode ser anterior à data de início");
        }
    }
}