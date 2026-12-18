package com.financas.movimentacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, UUID> {

    List<Movimentacao> findByContaIdInOrderByDataDescCriadoEmDesc(Collection<UUID> contaIds);

    void deleteByTransferenciaId(UUID transferenciaId);

    List<Movimentacao> findByDespesaIdOrderByDataDescCriadoEmDesc(UUID despesaId);

    List<Movimentacao> findByReceitaIdOrderByDataDescCriadoEmDesc(UUID receitaId);

    @Query("SELECT COALESCE(SUM(m.valor), 0) FROM Movimentacao m WHERE m.despesaId = :despesaId")
    BigDecimal somarValorPorDespesa(@Param("despesaId") UUID despesaId);

    @Query("SELECT COALESCE(SUM(m.valor), 0) FROM Movimentacao m WHERE m.receitaId = :receitaId")
    BigDecimal somarValorPorReceita(@Param("receitaId") UUID receitaId);

    List<Movimentacao> findByFaturaIdOrderByDataDescCriadoEmDesc(UUID faturaId);

    @Query("SELECT COALESCE(SUM(m.valor), 0) FROM Movimentacao m WHERE m.faturaId = :faturaId")
    BigDecimal somarValorPorFatura(@Param("faturaId") UUID faturaId);

    @Query("SELECT COALESCE(SUM(m.valor), 0) FROM Movimentacao m WHERE m.faturaId IN :faturaIds")
    BigDecimal somarValorPorFaturas(@Param("faturaIds") Collection<UUID> faturaIds);

    @Query("SELECT m.hashExterno FROM Movimentacao m WHERE m.contaId = :contaId AND m.hashExterno IN :hashes")
    Set<String> buscarHashesExistentes(@Param("contaId") UUID contaId, @Param("hashes") Collection<String> hashes);
}