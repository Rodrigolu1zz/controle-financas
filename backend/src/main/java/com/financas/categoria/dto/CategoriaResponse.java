package com.financas.categoria.dto;

import com.financas.categoria.Categoria;
import com.financas.categoria.TipoCategoria;

import java.util.UUID;

public record CategoriaResponse(UUID id, String nome, TipoCategoria tipo) {
    public static CategoriaResponse de(Categoria c) {
        return new CategoriaResponse(c.getId(), c.getNome(), c.getTipo());
    }
}
