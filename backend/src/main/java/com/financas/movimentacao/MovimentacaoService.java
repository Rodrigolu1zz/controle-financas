package com.financas.movimentacao;

import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.movimentacao.dto.MovimentacaoRequest;
import com.financas.movimentacao.dto.MovimentacaoResponse;
import com.financas.shared.RegraDeNegocioException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class MovimentacaoService {

    private final MovimentacaoRepository movimentacaoRepository;
    private final ContaRepository contaRepository;

    public MovimentacaoService(MovimentacaoRepository movimentacaoRepository, ContaRepository contaRepository) {
        this.movimentacaoRepository = movimentacaoRepository;
        this.contaRepository = contaRepository;
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> listarExtrato(
            UUID usuarioId, UUID contaId, TipoMovimentacao tipo, LocalDate dataInicio, LocalDate dataFim) {

        List<UUID> contasPermitidas;
        if (contaId != null) {
            contaRepository.findByIdAndUsuarioId(contaId, usuarioId)
                    .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));
            contasPermitidas = List.of(contaId);
        } else {
            contasPermitidas = contaRepository.findByUsuarioIdAndAtivaTrueOrderByNomeAsc(usuarioId).stream()
                    .map(Conta::getId)
                    .toList();
            if (contasPermitidas.isEmpty()) {
                return List.of();
            }
        }

        return movimentacaoRepository.findByContaIdInOrderByDataDescCriadoEmDesc(contasPermitidas).stream()
                .filter(m -> tipo == null || m.getTipo() == tipo)
                .filter(m -> dataInicio == null || !m.getData().isBefore(dataInicio))
                .filter(m -> dataFim == null || !m.getData().isAfter(dataFim))
                .map(MovimentacaoResponse::de)
                .toList();
    }

    @Transactional
    public MovimentacaoResponse registrarAvulsa(UUID usuarioId, MovimentacaoRequest req) {
        Conta conta = contaRepository.findByIdAndUsuarioId(req.contaId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));

        if (!conta.isAtiva()) {
            throw new RegraDeNegocioException("Não é possível movimentar uma conta arquivada");
        }

        Movimentacao mov = Movimentacao.avulsa(
                conta.getId(), req.tipo(), req.valor(), req.data(), req.descricao());

        return MovimentacaoResponse.de(movimentacaoRepository.save(mov));
    }

    @Transactional
    public void estornar(UUID usuarioId, UUID movimentacaoId) {
        Movimentacao mov = movimentacaoRepository.findById(movimentacaoId)
                .orElseThrow(() -> new EntityNotFoundException("Movimentação não encontrada"));

        contaRepository.findByIdAndUsuarioId(mov.getContaId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Movimentação não encontrada"));

        if (mov.getTransferenciaId() != null) {
            throw new RegraDeNegocioException("Estorne transferências pela rota /api/v1/transferencias/{id}");
        }

        movimentacaoRepository.delete(mov);
    }
}