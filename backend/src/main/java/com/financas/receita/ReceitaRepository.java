package com.financas.receita;

import com.financas.shared.StatusLancamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReceitaRepository extends JpaRepository<Receita, UUID> {
    List<Receita> findByUsuarioIdOrderByDataPrevistaDescCriadoEmDesc(UUID usuarioId);
    Optional<Receita> findByIdAndUsuarioId(UUID id, UUID usuarioId);
    boolean existsByRecorrenciaIdAndCompetenciaAnoAndCompetenciaMes(UUID recorrenciaId, Short ano, Short mes);
    List<Receita> findByRecorrenciaIdAndStatusAndDataPrevistaGreaterThanEqual(
            UUID recorrenciaId, StatusLancamento status, LocalDate data);
}