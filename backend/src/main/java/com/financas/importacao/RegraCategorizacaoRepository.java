package com.financas.importacao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegraCategorizacaoRepository extends JpaRepository<RegraCategorizacao, UUID> {

    List<RegraCategorizacao> findByUsuarioIdAndTipoOrderByCriadoEmDesc(UUID usuarioId, String tipo);

    Optional<RegraCategorizacao> findByUsuarioIdAndTipoAndPadraoTextoIgnoreCase(UUID usuarioId, String tipo, String padraoTexto);
}