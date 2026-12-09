package com.financas.conta;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContaRepository extends JpaRepository<Conta, UUID> {

    List<Conta> findByUsuarioIdAndAtivaTrueOrderByNomeAsc(UUID usuarioId);

    Optional<Conta> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    @Query(value = """
            SELECT conta_id AS contaId, saldo_atual AS saldoAtual
            FROM vw_saldos_contas
            WHERE usuario_id = :usuarioId
            """, nativeQuery = true)
    List<SaldoContaProjection> buscarSaldosPorUsuario(@Param("usuarioId") UUID usuarioId);
}