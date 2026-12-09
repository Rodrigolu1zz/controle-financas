package com.financas.despesa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DespesaRepository extends JpaRepository<Despesa, UUID> {
    List<Despesa> findByUsuarioIdOrderByDataVencimentoDescCriadoEmDesc(UUID usuarioId);
    Optional<Despesa> findByIdAndUsuarioId(UUID id, UUID usuarioId);
}