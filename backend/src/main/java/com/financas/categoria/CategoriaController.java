package com.financas.categoria;

import com.financas.categoria.dto.CategoriaResponse;
import com.financas.categoria.dto.CriarCategoriaRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public List<CategoriaResponse> listar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) TipoCategoria tipo) {
        return categoriaService.listar(UUID.fromString(jwt.getSubject()), tipo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse criar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CriarCategoriaRequest request) {
        return categoriaService.criar(UUID.fromString(jwt.getSubject()), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        categoriaService.excluir(UUID.fromString(jwt.getSubject()), id);
    }
}
