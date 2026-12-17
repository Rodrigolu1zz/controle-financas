package com.financas.recorrencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecorrenciaRepository extends JpaRepository<Recorrencia, UUID> {
    List<Recorrencia> findByUsuarioIdOrderByAtivaDescDescricaoAsc(UUID usuarioId);
    List<Recorrencia> findByUsuarioIdAndTipoOrderByAtivaDescDescricaoAsc(UUID usuarioId, TipoRecorrencia tipo);
    List<Recorrencia> findByUsuarioIdAndTipoAndAtivaTrue(UUID usuarioId, TipoRecorrencia tipo);
    Optional<Recorrencia> findByIdAndUsuarioId(UUID id, UUID usuarioId);
}