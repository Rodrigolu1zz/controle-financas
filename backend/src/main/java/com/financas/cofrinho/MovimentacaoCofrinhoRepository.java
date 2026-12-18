package com.financas.cofrinho;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovimentacaoCofrinhoRepository extends JpaRepository<MovimentacaoCofrinho, UUID> {
    List<MovimentacaoCofrinho> findByCofrinhoIdOrderByDataDescCriadoEmDesc(UUID cofrinhoId);
    Optional<MovimentacaoCofrinho> findByIdAndCofrinhoId(UUID id, UUID cofrinhoId);
}