package com.financas.importacao;

import com.financas.categoria.Categoria;
import com.financas.categoria.CategoriaRepository;
import com.financas.categoria.TipoCategoria;
import com.financas.conta.Conta;
import com.financas.conta.ContaRepository;
import com.financas.despesa.Despesa;
import com.financas.despesa.DespesaRepository;
import com.financas.importacao.dto.*;
import com.financas.movimentacao.Movimentacao;
import com.financas.movimentacao.MovimentacaoRepository;
import com.financas.movimentacao.TipoMovimentacao;
import com.financas.receita.Receita;
import com.financas.receita.ReceitaRepository;
import com.financas.shared.RegraDeNegocioException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
public class ImportacaoService {

    private static final long TAMANHO_MAXIMO_BYTES = 5L * 1024 * 1024;

    private final ContaRepository contaRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final DespesaRepository despesaRepository;
    private final ReceitaRepository receitaRepository;
    private final CategoriaRepository categoriaRepository;
    private final RegraCategorizacaoRepository regraRepository;

    public ImportacaoService(
            ContaRepository contaRepository,
            MovimentacaoRepository movimentacaoRepository,
            DespesaRepository despesaRepository,
            ReceitaRepository receitaRepository,
            CategoriaRepository categoriaRepository,
            RegraCategorizacaoRepository regraRepository) {
        this.contaRepository = contaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.despesaRepository = despesaRepository;
        this.receitaRepository = receitaRepository;
        this.categoriaRepository = categoriaRepository;
        this.regraRepository = regraRepository;
    }

    @Transactional(readOnly = true)
    public ImportacaoPreviewResponse gerarPreview(UUID usuarioId, MultipartFile arquivo, UUID contaIdInformada) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RegraDeNegocioException("Selecione um arquivo OFX ou CSV.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO_BYTES) {
            throw new RegraDeNegocioException("O arquivo excede o limite de 5 MB.");
        }

        byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException e) {
            throw new RegraDeNegocioException("Não foi possível ler o arquivo enviado.");
        }

        ExtratoParser.ResultadoParse parsed = ExtratoParser.parse(arquivo.getOriginalFilename(), bytes);

        List<Conta> contas = contaRepository.findByUsuarioIdAndAtivaTrueOrderByNomeAsc(usuarioId);
        UUID contaSugeridaId = identificarConta(contas, contaIdInformada, parsed.bancoDetectado(), parsed.agenciaDetectada(), parsed.contaDetectada());

        List<String> hashes = parsed.transacoes().stream().map(ExtratoParser.TransacaoBruta::hashExterno).toList();
        Set<String> existentes = (contaSugeridaId != null && !hashes.isEmpty())
                ? movimentacaoRepository.buscarHashesExistentes(contaSugeridaId, hashes)
                : Set.of();

        List<RegraCategorizacao> regrasSaida = regraRepository.findByUsuarioIdAndTipoOrderByCriadoEmDesc(usuarioId, "SAIDA");
        List<RegraCategorizacao> regrasEntrada = regraRepository.findByUsuarioIdAndTipoOrderByCriadoEmDesc(usuarioId, "ENTRADA");

        List<String> catsDespesa = categoriaRepository.findByUsuarioIdAndTipoOrderByNomeAsc(usuarioId, TipoCategoria.DESPESA)
                .stream().map(Categoria::getNome).toList();
        List<String> catsReceita = categoriaRepository.findByUsuarioIdAndTipoOrderByNomeAsc(usuarioId, TipoCategoria.RECEITA)
                .stream().map(Categoria::getNome).toList();

        List<ImportacaoPreviewItem> itens = new ArrayList<>();
        int duplicados = 0;

        for (ExtratoParser.TransacaoBruta t : parsed.transacoes()) {
            boolean dup = existentes.contains(t.hashExterno());
            if (dup) duplicados++;

            String catSugerida = sugerirCategoria(
                    t.descricao(),
                    t.tipo(),
                    t.tipo() == TipoMovimentacao.SAIDA ? regrasSaida : regrasEntrada,
                    t.tipo() == TipoMovimentacao.SAIDA ? catsDespesa : catsReceita
            );

            itens.add(new ImportacaoPreviewItem(
                    t.hashExterno(),
                    t.data(),
                    t.descricao(),
                    t.valor(),
                    t.tipo(),
                    catSugerida,
                    dup
            ));
        }

        return new ImportacaoPreviewResponse(
                parsed.formato(),
                parsed.bancoDetectado(),
                parsed.agenciaDetectada(),
                parsed.contaDetectada(),
                contaSugeridaId,
                itens.size(),
                duplicados,
                itens
        );
    }

    @Transactional
    public ImportacaoResultadoResponse confirmar(UUID usuarioId, ImportacaoConfirmarRequest req) {
        Conta conta = contaRepository.findByIdAndUsuarioId(req.contaId(), usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Conta não encontrada"));

        List<String> hashes = req.itens().stream().map(ImportacaoConfirmarItemRequest::hashExterno).toList();
        Set<String> existentes = new HashSet<>(movimentacaoRepository.buscarHashesExistentes(conta.getId(), hashes));

        int importados = 0;
        int ignorados = 0;
        int regrasAprendidas = 0;

        for (ImportacaoConfirmarItemRequest item : req.itens()) {
            if (existentes.contains(item.hashExterno())) {
                ignorados++;
                continue;
            }

            String descricao = item.descricao().trim();
            String categoria = (item.categoria() == null || item.categoria().isBlank())
                    ? "Outros"
                    : item.categoria().trim();

            if (item.tipo() == TipoMovimentacao.SAIDA) {
                Despesa despesa = new Despesa(usuarioId, descricao, categoria, item.valor(), item.data());
                despesa.marcarComoConcluida();
                despesa = despesaRepository.save(despesa);

                Movimentacao mov = Movimentacao.deDespesa(conta.getId(), item.valor(), item.data(), descricao, despesa.getId());
                mov.definirHashExterno(item.hashExterno());
                movimentacaoRepository.save(mov);
            } else {
                Receita receita = new Receita(usuarioId, descricao, categoria, item.valor(), item.data());
                receita.atualizarStatusPorValorRecebido(item.valor());
                receita = receitaRepository.save(receita);

                Movimentacao mov = Movimentacao.deReceita(conta.getId(), item.valor(), item.data(), descricao, receita.getId());
                mov.definirHashExterno(item.hashExterno());
                movimentacaoRepository.save(mov);
            }

            existentes.add(item.hashExterno());
            importados++;

            boolean aprender = item.salvarRegra() == null || item.salvarRegra();
            if (aprender && !categoria.equalsIgnoreCase("Outros")) {
                String padrao = extrairPadraoRegra(descricao);
                if (padrao != null) {
                    String tipoStr = item.tipo().name();
                    Optional<RegraCategorizacao> existente = regraRepository
                            .findByUsuarioIdAndTipoAndPadraoTextoIgnoreCase(usuarioId, tipoStr, padrao);
                    if (existente.isPresent()) {
                        if (!existente.get().getCategoria().equalsIgnoreCase(categoria)) {
                            existente.get().atualizarCategoria(categoria);
                            regrasAprendidas++;
                        }
                    } else {
                        regraRepository.save(new RegraCategorizacao(usuarioId, padrao, categoria, tipoStr));
                        regrasAprendidas++;
                    }
                }
            }
        }

        return new ImportacaoResultadoResponse(importados, ignorados, regrasAprendidas);
    }

    private UUID identificarConta(List<Conta> contas, UUID contaInformada, String banco, String agencia, String numeroConta) {
        if (contaInformada != null && contas.stream().anyMatch(c -> c.getId().equals(contaInformada))) {
            return contaInformada;
        }

        String numNorm = normalizarDigitos(numeroConta);
        String agNorm = normalizarDigitos(agencia);
        String bancoNorm = normalizarDigitos(banco);

        if (!numNorm.isEmpty()) {
            for (Conta c : contas) {
                String cNum = normalizarDigitos(c.getNumeroConta());
                if (cNum.isEmpty()) continue;
                boolean bateConta = cNum.equals(numNorm) || cNum.endsWith(numNorm) || numNorm.endsWith(cNum);
                if (!bateConta) continue;

                String cAg = normalizarDigitos(c.getAgencia());
                boolean bateAg = agNorm.isEmpty() || cAg.isEmpty() || cAg.equals(agNorm);

                String cBanco = normalizarDigitos(c.getCodigoBanco());
                boolean bateBanco = bancoNorm.isEmpty() || cBanco.isEmpty() || cBanco.equals(bancoNorm);

                if (bateAg && bateBanco) {
                    return c.getId();
                }
            }
        }

        return contas.size() == 1 ? contas.get(0).getId() : null;
    }

    private String normalizarDigitos(String raw) {
        if (raw == null) return "";
        String digitos = raw.replaceAll("\\D", "").replaceFirst("^0+(?!$)", "");
        return digitos;
    }

    private String sugerirCategoria(
            String descricao,
            TipoMovimentacao tipo,
            List<RegraCategorizacao> regras,
            List<String> categoriasUsuario) {

        String descNorm = ExtratoParser.normalizarChave(descricao);

        RegraCategorizacao melhorRegra = null;
        for (RegraCategorizacao r : regras) {
            String padraoNorm = ExtratoParser.normalizarChave(r.getPadraoTexto());
            if (!padraoNorm.isEmpty() && descNorm.contains(padraoNorm)) {
                if (melhorRegra == null || padraoNorm.length() > melhorRegra.getPadraoTexto().length()) {
                    melhorRegra = r;
                }
            }
        }
        if (melhorRegra != null) {
            return melhorRegra.getCategoria();
        }

        String sugestaoBase = heuristicaPorPalavras(descNorm, tipo);
        if (sugestaoBase != null) {
            for (String cat : categoriasUsuario) {
                if (ExtratoParser.normalizarChave(cat).equals(ExtratoParser.normalizarChave(sugestaoBase))) {
                    return cat;
                }
            }
            return sugestaoBase;
        }

        return categoriasUsuario.isEmpty() ? "Outros" : categoriasUsuario.get(0);
    }

    private String heuristicaPorPalavras(String d, TipoMovimentacao tipo) {
        if (tipo == TipoMovimentacao.ENTRADA) {
            if (d.contains("salario") || d.contains("folha") || d.contains("remuneracao") || d.contains("pro labore")) return "Salário";
            if (d.contains("rendimento") || d.contains("dividendo") || d.contains("juros") || d.contains("cdb")) return "Investimentos";
            if (d.contains("reembolso") || d.contains("estorno") || d.contains("cashback")) return "Reembolso";
            return "Outros";
        }
        if (d.contains("ifood") || d.contains("mercado") || d.contains("supermerc") || d.contains("padaria")
                || d.contains("restaurante") || d.contains("lanch") || d.contains("burger") || d.contains("pizza") || d.contains("cafe")) {
            return "Alimentação";
        }
        if (d.contains("uber") || d.contains("99pop") || d.contains("99app") || d.contains("posto")
                || d.contains("combust") || d.contains("estacionamento") || d.contains("pedagio")) {
            return "Transporte";
        }
        if (d.contains("aluguel") || d.contains("condominio") || d.contains("energia") || d.contains("celpe")
                || d.contains("neoenergia") || d.contains("compesa") || d.contains("agua") || d.contains("internet") || d.contains("claro") || d.contains("vivo") || d.contains("tim")) {
            return "Moradia";
        }
        if (d.contains("farmacia") || d.contains("drogaria") || d.contains("raia") || d.contains("drogasil")
                || d.contains("clinica") || d.contains("hospital") || d.contains("medico") || d.contains("unimed")) {
            return "Saúde";
        }
        if (d.contains("netflix") || d.contains("spotify") || d.contains("amazon prime") || d.contains("disney")
                || d.contains("youtube") || d.contains("cinema") || d.contains("steam")) {
            return "Lazer";
        }
        return "Outros";
    }

    private String extrairPadraoRegra(String descricao) {
        String norm = ExtratoParser.normalizarChave(descricao)
                .replaceAll("\\b\\d+\\b", " ")
                .replaceAll("\\b(pix|ted|doc|compra|debito|credito|pagto|pagamento|enviado|recebido|transf|transferencia|para|de|da|do|em|no|na)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (norm.length() < 4) return null;
        return norm.length() > 60 ? norm.substring(0, 60).trim() : norm;
    }
}