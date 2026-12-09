package com.financas.transferencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferenciaRepository extends JpaRepository<Transferencia, UUID> {

    List<Transferencia> findByUsuarioIdOrderByDataDescCriadoEmDesc(UUID usuarioId);

    Optional<Transferencia> findByIdAndUsuarioId(UUID id, UUID usuarioId);
}