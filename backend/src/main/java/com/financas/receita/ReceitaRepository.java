package com.financas.receita;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReceitaRepository extends JpaRepository<Receita, UUID> {
    List<Receita> findByUsuarioIdOrderByDataPrevistaDescCriadoEmDesc(UUID usuarioId);
    Optional<Receita> findByIdAndUsuarioId(UUID id, UUID usuarioId);
}