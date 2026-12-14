package com.financas.categoria;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoriaRepository extends JpaRepository<Categoria, UUID> {
    List<Categoria> findByUsuarioIdOrderByTipoAscNomeAsc(UUID usuarioId);
    List<Categoria> findByUsuarioIdAndTipoOrderByNomeAsc(UUID usuarioId, TipoCategoria tipo);
    boolean existsByUsuarioIdAndTipoAndNomeIgnoreCase(UUID usuarioId, TipoCategoria tipo, String nome);
    Optional<Categoria> findByIdAndUsuarioId(UUID id, UUID usuarioId);
}
