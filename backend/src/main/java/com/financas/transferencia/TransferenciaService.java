package com.financas.transferencia;

import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.MovimentacaoRepository;
import com.financas.movimentacao.TipoMovimentacao;
import com.financas.shared.RegraDeNegocioException;
import com.financas.transferencia.dto.TransferenciaRequest;
import com.financas.transferencia.dto.TransferenciaResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TransferenciaService {

    private final TransferenciaRepository transferenciaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final ContaRepository contaRepository;

    public TransferenciaService(
            TransferenciaRepository transferenciaRepository,
            MovimentacaoRepository movimentacaoRepository,
            ContaRepository contaRepository) {
        this.transferenciaRepository = transferenciaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.contaRepository = contaRepository;
    }

    @Transactional(readOnly = true)
    public List<TransferenciaResponse> listar(UUID usuarioId) {
        return transferenciaRepository.findByUsuarioIdOrderByDataDescCriadoEmDesc(usuarioId).stream()
                .map(TransferenciaResponse::de)
                .toList();
    }

    @Transactional
    public TransferenciaResponse executar(UUID usuarioId, TransferenciaRequest req) {
        if (req.contaOrigemId().equals(req.contaDestinoId())) {
            throw new RegraDeNegocioException("Conta de origem e destino devem ser diferentes");
        }

        Conta origem = contaRepository.findByIdAndUsuarioId(req.contaOrigemId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta de origem não encontrada"));
        Conta destino = contaRepository.findByIdAndUsuarioId(req.contaDestinoId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta de destino não encontrada"));

        if (!origem.isAtiva() || !destino.isAtiva()) {
            throw new RegraDeNegocioException("Ambas as contas devem estar ativas para transferir");
        }

        Transferencia salva = transferenciaRepository.save(new Transferencia(
                usuarioId, origem.getId(), destino.getId(), req.valor(), req.data(), req.descricao()));

        String descSaida = req.descricao() != null ? req.descricao() : "Transferência para " + destino.getNome();
        String descEntrada = req.descricao() != null ? req.descricao() : "Transferência de " + origem.getNome();

        Movimentacao saida = Movimentacao.deTransferencia(
                origem.getId(), TipoMovimentacao.SAIDA, salva.getValor(), salva.getData(), descSaida, salva.getId());
        Movimentacao entrada = Movimentacao.deTransferencia(
                destino.getId(), TipoMovimentacao.ENTRADA, salva.getValor(), salva.getData(), descEntrada, salva.getId());

        movimentacaoRepository.saveAll(List.of(saida, entrada));

        return TransferenciaResponse.de(salva);
    }

    @Transactional
    public void estornar(UUID usuarioId, UUID transferenciaId) {
        Transferencia transferencia = transferenciaRepository.findByIdAndUsuarioId(transferenciaId, usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Transferência não encontrada"));

        movimentacaoRepository.deleteByTransferenciaId(transferencia.getId());
        transferenciaRepository.delete(transferencia);
    }
}