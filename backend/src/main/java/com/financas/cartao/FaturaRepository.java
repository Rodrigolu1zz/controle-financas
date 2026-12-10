package com.financas.cartao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FaturaRepository extends JpaRepository<Fatura, UUID> {
    List<Fatura> findByCartaoIdOrderByAnoReferenciaDescMesReferenciaDesc(UUID cartaoId);
    Optional<Fatura> findByCartaoIdAndAnoReferenciaAndMesReferencia(UUID cartaoId, Short ano, Short mes);
}