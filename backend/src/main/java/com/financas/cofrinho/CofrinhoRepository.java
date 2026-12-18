package com.financas.cofrinho;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CofrinhoRepository extends JpaRepository<Cofrinho, UUID> {

    List<Cofrinho> findByContaIdAndUsuarioIdAndAtivoTrueOrderByNomeAsc(UUID contaId, UUID usuarioId);

    Optional<Cofrinho> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    @Query(value = """
            SELECT c.conta_id AS contaId,
                   COALESCE(SUM(CASE WHEN m.tipo = 'RESGATE' THEN -m.valor ELSE m.valor END), 0) AS total
            FROM cofrinhos c
            LEFT JOIN movimentacoes_cofrinho m ON m.cofrinho_id = c.id
            WHERE c.usuario_id = :usuarioId AND c.ativo = TRUE
            GROUP BY c.conta_id
            """, nativeQuery = true)
    List<TotalCofrinhoContaProjection> buscarTotaisPorConta(@Param("usuarioId") UUID usuarioId);

    @Query(value = """
            SELECT c.id AS cofrinhoId,
                   COALESCE(SUM(CASE WHEN m.tipo = 'RESGATE' THEN -m.valor ELSE m.valor END), 0) AS saldo
            FROM cofrinhos c
            LEFT JOIN movimentacoes_cofrinho m ON m.cofrinho_id = c.id
            WHERE c.conta_id = :contaId AND c.usuario_id = :usuarioId AND c.ativo = TRUE
            GROUP BY c.id
            """, nativeQuery = true)
    List<SaldoCofrinhoProjection> buscarSaldosDaConta(@Param("contaId") UUID contaId, @Param("usuarioId") UUID usuarioId);

    @Query(value = """
            SELECT COALESCE(SUM(CASE WHEN m.tipo = 'RESGATE' THEN -m.valor ELSE m.valor END), 0)
            FROM movimentacoes_cofrinho m
            WHERE m.cofrinho_id = :cofrinhoId
            """, nativeQuery = true)
    BigDecimal calcularSaldoCofrinho(@Param("cofrinhoId") UUID cofrinhoId);

    @Query(value = """
            SELECT COALESCE(SUM(CASE WHEN m.tipo = 'RESGATE' THEN -m.valor ELSE m.valor END), 0)
            FROM cofrinhos c
            JOIN movimentacoes_cofrinho m ON m.cofrinho_id = c.id
            WHERE c.conta_id = :contaId AND c.ativo = TRUE
            """, nativeQuery = true)
    BigDecimal somarCofrinhosDaConta(@Param("contaId") UUID contaId);
}