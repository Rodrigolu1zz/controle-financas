package com.financas.orcamento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrcamentoRepository extends JpaRepository<Orcamento, UUID> {
    List<Orcamento> findByUsuarioIdOrderByCategoriaAsc(UUID usuarioId);
    Optional<Orcamento> findByIdAndUsuarioId(UUID id, UUID usuarioId);
    Optional<Orcamento> findByUsuarioIdAndCategoriaIgnoreCase(UUID usuarioId, String categoria);
}