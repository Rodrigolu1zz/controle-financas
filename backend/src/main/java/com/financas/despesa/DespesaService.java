package com.financas.despesa;

import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.despesa.dto.DespesaRequest;
import com.financas.despesa.dto.DespesaResponse;
import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.MovimentacaoRepository;
import com.financas.movimentacao.dto.MovimentacaoResponse;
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
public class DespesaService {

    private final DespesaRepository despesaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final ContaRepository contaRepository;
    private final RecorrenciaService recorrenciaService;

    public DespesaService(
            DespesaRepository despesaRepository,
            MovimentacaoRepository movimentacaoRepository,
            ContaRepository contaRepository,
            RecorrenciaService recorrenciaService) {
        this.despesaRepository = despesaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.contaRepository = contaRepository;
        this.recorrenciaService = recorrenciaService;
    }

    @Transactional
    public List<DespesaResponse> listar(UUID usuarioId, Integer ano, Integer mes, String categoria) {
        recorrenciaService.gerarOcorrenciasPendentes(usuarioId, TipoRecorrencia.DESPESA, ano, mes);

        String catFiltro = (categoria != null && !categoria.isBlank()) ? categoria.trim() : null;

        return despesaRepository.findByUsuarioIdOrderByDataVencimentoAscCriadoEmAsc(usuarioId).stream()
                .filter(d -> ano == null || d.getDataVencimento().getYear() == ano)
                .filter(d -> mes == null || d.getDataVencimento().getMonthValue() == mes)
                .filter(d -> catFiltro == null || d.getCategoria().equalsIgnoreCase(catFiltro))
                .map(d -> {
                    BigDecimal pago = (d.getFaturaId() != null && d.getStatus() == StatusLancamento.CONCLUIDA)
                            ? d.getValorTotal()
                            : movimentacaoRepository.somarValorPorDespesa(d.getId());
                    return DespesaResponse.de(d, pago, List.of());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public DespesaResponse buscarPorId(UUID usuarioId, UUID despesaId) {
        Despesa despesa = despesaRepository.findByIdAndUsuarioId(despesaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Despesa não encontrada"));
        return montarDetalhe(despesa);
    }

    @Transactional
    public DespesaResponse criar(UUID usuarioId, DespesaRequest req) {
        Despesa despesa = new Despesa(
                usuarioId, req.descricao().trim(), req.categoria().trim(), req.valorTotal(), req.dataVencimento());

        if (Boolean.TRUE.equals(req.recorrente())) {
            Recorrencia rec = recorrenciaService.criarSemGerar(
                    usuarioId,
                    TipoRecorrencia.DESPESA,
                    despesa.getDescricao(),
                    despesa.getCategoria(),
                    despesa.getValorTotal(),
                    despesa.getDataVencimento(),
                    req.dataFimRecorrencia()
            );
            despesa.vincularRecorrencia(
                    rec.getId(),
                    (short) despesa.getDataVencimento().getYear(),
                    (short) despesa.getDataVencimento().getMonthValue()
            );
        }

        despesa = despesaRepository.save(despesa);

        if (Boolean.TRUE.equals(req.recorrente())) {
            recorrenciaService.gerarOcorrenciasPendentes(usuarioId, TipoRecorrencia.DESPESA, null, null);
        }

        if (req.contaIdPagamentoImediato() != null) {
            return registrarPagamento(usuarioId, despesa.getId(), new LiquidacaoRequest(
                    req.contaIdPagamentoImediato(), req.valorTotal(), despesa.getDataVencimento(), despesa.getDescricao()));
        }

        return DespesaResponse.de(despesa, BigDecimal.ZERO, List.of());
    }

    @Transactional
    public DespesaResponse atualizar(UUID usuarioId, UUID despesaId, DespesaRequest req) {
        Despesa despesa = despesaRepository.findByIdAndUsuarioId(despesaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Despesa não encontrada"));

        if (despesa.getStatus() == StatusLancamento.CANCELADA) {
            throw new RegraDeNegocioException("Não é possível editar uma despesa cancelada");
        }

        if (despesa.getFaturaId() != null) {
            if (despesa.getStatus() == StatusLancamento.CONCLUIDA
                    && req.valorTotal().compareTo(despesa.getValorTotal()) != 0) {
                throw new RegraDeNegocioException("Não é possível alterar o valor de uma compra com fatura já paga");
            }
            despesa.atualizar(req.descricao().trim(), req.categoria().trim(), req.valorTotal(), null);
            return montarDetalhe(despesa);
        }

        BigDecimal valorPagoAtual = movimentacaoRepository.somarValorPorDespesa(despesaId);
        if (req.valorTotal().compareTo(valorPagoAtual) < 0) {
            throw new RegraDeNegocioException(
                    "O valor total não pode ser menor que o valor já pago (R$ " + valorPagoAtual + ")");
        }

        despesa.atualizar(req.descricao().trim(), req.categoria().trim(), req.valorTotal(), req.dataVencimento());
        despesa.atualizarStatusPorValorPago(valorPagoAtual);

        return montarDetalhe(despesa);
    }

    @Transactional
    public DespesaResponse registrarPagamento(UUID usuarioId, UUID despesaId, LiquidacaoRequest req) {
        Despesa despesa = despesaRepository.findByIdAndUsuarioId(despesaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Despesa não encontrada"));

        if (despesa.getFaturaId() != null) {
            throw new RegraDeNegocioException("Despesas de cartão devem ser quitadas pelo pagamento da fatura");
        }
        if (despesa.getStatus() == StatusLancamento.CANCELADA || despesa.getStatus() == StatusLancamento.CONCLUIDA) {
            throw new RegraDeNegocioException("Esta despesa já está " + despesa.getStatus().name().toLowerCase());
        }

        Conta conta = contaRepository.findByIdAndUsuarioId(req.contaId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));
        if (!conta.isAtiva()) {
            throw new RegraDeNegocioException("Não é possível pagar usando uma conta arquivada");
        }

        BigDecimal valorPagoAtual = movimentacaoRepository.somarValorPorDespesa(despesaId);
        BigDecimal restante = despesa.getValorTotal().subtract(valorPagoAtual);

        if (req.valor().compareTo(restante) > 0) {
            throw new RegraDeNegocioException("Valor informado excede o restante a pagar (R$ " + restante + ")");
        }

        String desc = req.descricao() != null ? req.descricao() : "Pagamento: " + despesa.getDescricao();
        movimentacaoRepository.save(Movimentacao.deDespesa(
                conta.getId(), req.valor(), req.data(), desc, despesa.getId()));

        BigDecimal novoValorPago = valorPagoAtual.add(req.valor());
        despesa.atualizarStatusPorValorPago(novoValorPago);

        return montarDetalhe(despesa);
    }

    @Transactional
    public void cancelar(UUID usuarioId, UUID despesaId) {
        Despesa despesa = despesaRepository.findByIdAndUsuarioId(despesaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Despesa não encontrada"));

        BigDecimal valorPago = movimentacaoRepository.somarValorPorDespesa(despesaId);
        if (valorPago.compareTo(BigDecimal.ZERO) > 0) {
            throw new RegraDeNegocioException("Estorne os pagamentos existentes antes de cancelar esta despesa");
        }
        despesa.cancelar();
    }

    private DespesaResponse montarDetalhe(Despesa despesa) {
        List<MovimentacaoResponse> pagamentos = movimentacaoRepository
                .findByDespesaIdOrderByDataDescCriadoEmDesc(despesa.getId()).stream()
                .map(MovimentacaoResponse::de)
                .toList();
        BigDecimal valorPago = (despesa.getFaturaId() != null && despesa.getStatus() == StatusLancamento.CONCLUIDA)
                ? despesa.getValorTotal()
                : pagamentos.stream()
                        .map(MovimentacaoResponse::valor)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        return DespesaResponse.de(despesa, valorPago, pagamentos);
    }
}