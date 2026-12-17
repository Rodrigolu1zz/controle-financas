package com.financas.despesa;

import com.financas.shared.StatusLancamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DespesaRepository extends JpaRepository<Despesa, UUID> {
    List<Despesa> findByUsuarioIdOrderByDataVencimentoAscCriadoEmAsc(UUID usuarioId);
    Optional<Despesa> findByIdAndUsuarioId(UUID id, UUID usuarioId);
    List<Despesa> findByFaturaIdOrderByCriadoEmDesc(UUID faturaId);
    boolean existsByRecorrenciaIdAndCompetenciaAnoAndCompetenciaMes(UUID recorrenciaId, Short ano, Short mes);
    List<Despesa> findByRecorrenciaIdAndStatusAndDataVencimentoGreaterThanEqual(
            UUID recorrenciaId, StatusLancamento status, LocalDate data);

    @Query("SELECT COALESCE(SUM(d.valorTotal), 0) FROM Despesa d WHERE d.faturaId = :faturaId AND d.status <> :cancelada")
    BigDecimal somarValorPorFatura(
            @Param("faturaId") UUID faturaId,
            @Param("cancelada") StatusLancamento cancelada);

    @Query("SELECT COALESCE(SUM(d.valorTotal), 0) FROM Despesa d WHERE d.faturaId IN :faturaIds AND d.status <> :cancelada")
    BigDecimal somarValorPorFaturas(
            @Param("faturaIds") Collection<UUID> faturaIds,
            @Param("cancelada") StatusLancamento cancelada);
}