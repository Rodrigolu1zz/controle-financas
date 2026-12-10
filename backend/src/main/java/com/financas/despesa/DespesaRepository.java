package com.financas.despesa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Collection;

public interface DespesaRepository extends JpaRepository<Despesa, UUID> {
    List<Despesa> findByUsuarioIdOrderByDataVencimentoDescCriadoEmDesc(UUID usuarioId);
    Optional<Despesa> findByIdAndUsuarioId(UUID id, UUID usuarioId);
    List<Despesa> findByFaturaIdOrderByCriadoEmDesc(UUID faturaId);

    @Query("SELECT COALESCE(SUM(d.valorTotal), 0) FROM Despesa d WHERE d.faturaId = :faturaId AND d.status <> :cancelada")
    BigDecimal somarValorPorFatura(
            @Param("faturaId") UUID faturaId,
            @Param("cancelada") com.financas.shared.StatusLancamento cancelada);

    @Query("SELECT COALESCE(SUM(d.valorTotal), 0) FROM Despesa d WHERE d.faturaId IN :faturaIds AND d.status <> :cancelada")
    BigDecimal somarValorPorFaturas(
            @Param("faturaIds") Collection<UUID> faturaIds,
            @Param("cancelada") com.financas.shared.StatusLancamento cancelada);
}