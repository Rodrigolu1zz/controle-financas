package com.financas.categoria;

import com.financas.categoria.dto.CategoriaResponse;
import com.financas.categoria.dto.CriarCategoriaRequest;
import com.financas.shared.RegraDeNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar(UUID usuarioId, TipoCategoria tipo) {
        List<Categoria> lista = (tipo != null)
                ? categoriaRepository.findByUsuarioIdAndTipoOrderByNomeAsc(usuarioId, tipo)
                : categoriaRepository.findByUsuarioIdOrderByTipoAscNomeAsc(usuarioId);
        return lista.stream().map(CategoriaResponse::de).toList();
    }

    @Transactional
    public CategoriaResponse criar(UUID usuarioId, CriarCategoriaRequest req) {
        String nomeLimpo = req.nome().trim();
        if (categoriaRepository.existsByUsuarioIdAndTipoAndNomeIgnoreCase(usuarioId, req.tipo(), nomeLimpo)) {
            throw new RegraDeNegocioException("Já existe a categoria \"" + nomeLimpo + "\" para " + req.tipo().name().toLowerCase());
        }
        Categoria salva = categoriaRepository.save(new Categoria(usuarioId, nomeLimpo, req.tipo()));
        return CategoriaResponse.de(salva);
    }

    @Transactional
    public void excluir(UUID usuarioId, UUID categoriaId) {
        Categoria categoria = categoriaRepository.findByIdAndUsuarioId(categoriaId, usuarioId)
                .orElseThrow(() -> new RegraDeNegocioException("Categoria não encontrada"));
        categoriaRepository.delete(categoria);
    }
}
