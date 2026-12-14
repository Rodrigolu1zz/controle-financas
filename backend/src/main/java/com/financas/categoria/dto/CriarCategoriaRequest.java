package com.financas.categoria.dto;

import com.financas.categoria.TipoCategoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CriarCategoriaRequest(
        @NotBlank(message = "Informe o nome da categoria")
        @Size(max = 60, message = "O nome deve ter no máximo 60 caracteres")
        String nome,

        @NotNull(message = "Informe o tipo (DESPESA ou RECEITA)")
        TipoCategoria tipo
) {}
