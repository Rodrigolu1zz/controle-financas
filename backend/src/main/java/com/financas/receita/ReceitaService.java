package com.financas.receita;

import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.MovimentacaoRepository;
import com.financas.movimentacao.dto.MovimentacaoResponse;
import com.financas.receita.dto.ReceitaRequest;
import com.financas.receita.dto.ReceitaResponse;
import com.financas.recorrencia.Recorrencia;
import com.financas.recorrencia.RecorrenciaService;
import com.financas.recorrencia.TipoRecorrencia;
import com.financas.shared.LiquidacaoRequest;
import com.financas.shared.RegraDeNegocioException;
import com.financas.shared.StatusLancamento;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class ReceitaService {

    private final ReceitaRepository receitaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final ContaRepository contaRepository;
    private final RecorrenciaService recorrenciaService;

    public ReceitaService(
            ReceitaRepository receitaRepository,
            MovimentacaoRepository movimentacaoRepository,
            ContaRepository contaRepository,
            RecorrenciaService recorrenciaService) {
        this.receitaRepository = receitaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.contaRepository = contaRepository;
        this.recorrenciaService = recorrenciaService;
    }

    @Transactional
    public List<ReceitaResponse> listar(UUID usuarioId, Integer ano, Integer mes, String categoria) {
        recorrenciaService.gerarOcorrenciasPendentes(usuarioId, TipoRecorrencia.RECEITA, ano, mes);

        String catFiltro = (categoria != null && !categoria.isBlank()) ? categoria.trim() : null;

        return receitaRepository.findByUsuarioIdOrderByDataPrevistaDescCriadoEmDesc(usuarioId).stream()
                .filter(r -> ano == null || r.getDataPrevista().getYear() == ano)
                .filter(r -> mes == null || r.getDataPrevista().getMonthValue() == mes)
                .filter(r -> catFiltro == null || r.getCategoria().equalsIgnoreCase(catFiltro))
                .map(r -> {
                    BigDecimal recebido = movimentacaoRepository.somarValorPorReceita(r.getId());
                    return ReceitaResponse.de(r, recebido, List.of());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public ReceitaResponse buscarPorId(UUID usuarioId, UUID receitaId) {
        Receita receita = receitaRepository.findByIdAndUsuarioId(receitaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Receita não encontrada"));
        return montarDetalhe(receita);
    }

    @Transactional
    public ReceitaResponse criar(UUID usuarioId, ReceitaRequest req) {
        Receita receita = new Receita(
                usuarioId, req.descricao().trim(), req.categoria().trim(), req.valorPrevisto(), req.dataPrevista());

        if (Boolean.TRUE.equals(req.recorrente())) {
            Recorrencia rec = recorrenciaService.criarSemGerar(
                    usuarioId,
                    TipoRecorrencia.RECEITA,
                    receita.getDescricao(),
                    receita.getCategoria(),
                    receita.getValorPrevisto(),
                    receita.getDataPrevista(),
                    req.dataFimRecorrencia()
            );
            receita.vincularRecorrencia(
                    rec.getId(),
                    (short) receita.getDataPrevista().getYear(),
                    (short) receita.getDataPrevista().getMonthValue()
            );
        }

        receita = receitaRepository.save(receita);

        if (Boolean.TRUE.equals(req.recorrente())) {
            recorrenciaService.gerarOcorrenciasPendentes(usuarioId, TipoRecorrencia.RECEITA, null, null);
        }

        if (req.contaIdRecebimentoImediato() != null) {
            return registrarRecebimento(usuarioId, receita.getId(), new LiquidacaoRequest(
                    req.contaIdRecebimentoImediato(), req.valorPrevisto(), receita.getDataPrevista(), receita.getDescricao()));
        }

        return ReceitaResponse.de(receita, BigDecimal.ZERO, List.of());
    }

    @Transactional
    public ReceitaResponse atualizar(UUID usuarioId, UUID receitaId, ReceitaRequest req) {
        Receita receita = receitaRepository.findByIdAndUsuarioId(receitaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Receita não encontrada"));

        if (receita.getStatus() == StatusLancamento.CANCELADA) {
            throw new RegraDeNegocioException("Não é possível editar uma receita cancelada");
        }

        BigDecimal valorRecebidoAtual = movimentacaoRepository.somarValorPorReceita(receitaId);
        if (req.valorPrevisto().compareTo(valorRecebidoAtual) < 0) {
            throw new RegraDeNegocioException(
                    "O valor previsto não pode ser menor que o valor já recebido (R$ " + valorRecebidoAtual + ")");
        }

        receita.atualizar(req.descricao().trim(), req.categoria().trim(), req.valorPrevisto(), req.dataPrevista());
        receita.atualizarStatusPorValorRecebido(valorRecebidoAtual);

        return montarDetalhe(receita);
    }

    @Transactional
    public ReceitaResponse registrarRecebimento(UUID usuarioId, UUID receitaId, LiquidacaoRequest req) {
        Receita receita = receitaRepository.findByIdAndUsuarioId(receitaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Receita não encontrada"));

        if (receita.getStatus() == StatusLancamento.CANCELADA || receita.getStatus() == StatusLancamento.CONCLUIDA) {
            throw new RegraDeNegocioException("Esta receita já está " + receita.getStatus().name().toLowerCase());
        }

        Conta conta = contaRepository.findByIdAndUsuarioId(req.contaId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));
        if (!conta.isAtiva()) {
            throw new RegraDeNegocioException("Não é possível receber em uma conta arquivada");
        }

        BigDecimal valorRecebidoAtual = movimentacaoRepository.somarValorPorReceita(receitaId);
        BigDecimal restante = receita.getValorPrevisto().subtract(valorRecebidoAtual);

        if (req.valor().compareTo(restante) > 0) {
            throw new RegraDeNegocioException("Valor informado excede o restante a receber (R$ " + restante + ")");
        }

        String desc = req.descricao() != null ? req.descricao() : "Recebimento: " + receita.getDescricao();
        movimentacaoRepository.save(Movimentacao.deReceita(
                conta.getId(), req.valor(), req.data(), desc, receita.getId()));

        BigDecimal novoValorRecebido = valorRecebidoAtual.add(req.valor());
        receita.atualizarStatusPorValorRecebido(novoValorRecebido);

        return montarDetalhe(receita);
    }

    @Transactional
    public void cancelar(UUID usuarioId, UUID receitaId) {
        Receita receita = receitaRepository.findByIdAndUsuarioId(receitaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Receita não encontrada"));

        BigDecimal valorRecebido = movimentacaoRepository.somarValorPorReceita(receitaId);
        if (valorRecebido.compareTo(BigDecimal.ZERO) > 0) {
            throw new RegraDeNegocioException("Estorne os recebimentos existentes antes de cancelar esta receita");
        }
        receita.cancelar();
    }

    private ReceitaResponse montarDetalhe(Receita receita) {
        List<MovimentacaoResponse> recebimentos = movimentacaoRepository
                .findByReceitaIdOrderByDataDescCriadoEmDesc(receita.getId()).stream()
                .map(MovimentacaoResponse::de)
                .toList();
        BigDecimal valorRecebido = recebimentos.stream()
                .map(MovimentacaoResponse::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return ReceitaResponse.de(receita, valorRecebido, recebimentos);
    }
}