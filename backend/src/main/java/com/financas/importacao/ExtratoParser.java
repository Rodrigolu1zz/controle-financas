package com.financas.importacao;

import com.financas.movimentacao.TipoMovimentacao;
import com.financas.shared.RegraDeNegocioException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ExtratoParser {

    private static final Pattern STMTTRN_PATTERN = Pattern.compile("<STMTTRN>(.*?)</STMTTRN>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private ExtratoParser() {}

    public record TransacaoBruta(
            String hashExterno,
            LocalDate data,
            String descricao,
            BigDecimal valor,
            TipoMovimentacao tipo
    ) {}

    public record ResultadoParse(
            String formato,
            String bancoDetectado,
            String agenciaDetectada,
            String contaDetectada,
            List<TransacaoBruta> transacoes
    ) {}

    public static ResultadoParse parse(String nomeArquivo, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new RegraDeNegocioException("O arquivo enviado está vazio.");
        }

        String conteudo = decodificarTexto(bytes);
        String nomeLower = nomeArquivo != null ? nomeArquivo.toLowerCase(Locale.ROOT) : "";

        boolean ehOfx = nomeLower.endsWith(".ofx")
                || conteudo.toUpperCase(Locale.ROOT).contains("<OFX>")
                || conteudo.toUpperCase(Locale.ROOT).contains("<STMTTRN>");

        if (ehOfx) {
            return parseOfx(conteudo);
        }
        return parseCsv(conteudo);
    }

    private static String decodificarTexto(byte[] bytes) {
        String utf8 = new String(bytes, StandardCharsets.UTF_8);
        if (utf8.startsWith("\uFEFF")) {
            utf8 = utf8.substring(1);
        }
        if (utf8.contains("\uFFFD")) {
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }
        return utf8;
    }

    private static ResultadoParse parseOfx(String conteudo) {
        String banco = extrairTagOfx(conteudo, "BANKID");
        String agencia = extrairTagOfx(conteudo, "BRANCHID");
        String conta = extrairTagOfx(conteudo, "ACCTID");

        List<TransacaoBruta> lista = new ArrayList<>();
        Matcher matcher = STMTTRN_PATTERN.matcher(conteudo);
        Map<String, Integer> contadorSemFitId = new HashMap<>();

        while (matcher.find()) {
            String bloco = matcher.group(1);
            String dtPosted = extrairTagOfx(bloco, "DTPOSTED");
            String trnAmt = extrairTagOfx(bloco, "TRNAMT");
            String memo = extrairTagOfx(bloco, "MEMO");
            String name = extrairTagOfx(bloco, "NAME");
            String fitId = extrairTagOfx(bloco, "FITID");

            LocalDate data = parseDataOfx(dtPosted);
            BigDecimal valorAssinado = parseValor(trnAmt);
            if (data == null || valorAssinado == null || valorAssinado.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }

            TipoMovimentacao tipo = valorAssinado.compareTo(BigDecimal.ZERO) >= 0
                    ? TipoMovimentacao.ENTRADA
                    : TipoMovimentacao.SAIDA;
            BigDecimal valorAbs = valorAssinado.abs().setScale(2, RoundingMode.HALF_UP);

            String descricao = escolherDescricao(memo, name);
            String hash;
            if (fitId != null && !fitId.isBlank()) {
                String limpo = "OFX:" + fitId.trim();
                hash = limpo.length() <= 120 ? limpo : "OFX:" + sha256(fitId.trim());
            } else {
                String chaveBase = data + "|" + tipo + "|" + valorAbs.toPlainString() + "|" + normalizarChave(descricao);
                int seq = contadorSemFitId.merge(chaveBase, 1, Integer::sum);
                hash = "OFX:" + sha256(chaveBase + "|" + seq);
            }

            lista.add(new TransacaoBruta(hash, data, descricao, valorAbs, tipo));
        }

        if (lista.isEmpty()) {
            throw new RegraDeNegocioException("Nenhum lançamento encontrado no arquivo OFX.");
        }

        return new ResultadoParse("OFX", banco, agencia, conta, lista);
    }

    private static ResultadoParse parseCsv(String conteudo) {
        List<String> linhas = conteudo.lines()
                .map(String::trim)
                .filter(l -> !l.isEmpty())
                .toList();

        if (linhas.size() < 2) {
            throw new RegraDeNegocioException("O arquivo CSV precisa conter cabeçalho e ao menos uma linha de lançamento.");
        }

        char separador = detectarSeparador(linhas.get(0));
        int idxCabecalho = 0;
        int colData = -1;
        int colDesc = -1;
        int colValor = -1;
        int colTipo = -1;

        for (int i = 0; i < Math.min(linhas.size(), 10); i++) {
            List<String> cols = splitCsv(linhas.get(i), separador);
            int d = -1, desc = -1, v = -1, t = -1;
            for (int c = 0; c < cols.size(); c++) {
                String h = normalizarChave(cols.get(c));
                if (d == -1 && (h.contains("data") || h.equals("date") || h.equals("dt"))) d = c;
                else if (v == -1 && (h.contains("valor") || h.contains("amount") || h.contains("quantia") || h.contains("value"))) v = c;
                else if (desc == -1 && (h.contains("desc") || h.contains("hist") || h.contains("lanc") || h.contains("memo") || h.contains("estab") || h.contains("titu") || h.contains("nome"))) desc = c;
                else if (t == -1 && (h.equals("tipo") || h.equals("type") || h.contains("natureza") || h.equals("dc"))) t = c;
            }
            if (d != -1 && v != -1) {
                idxCabecalho = i;
                colData = d;
                colDesc = desc;
                colValor = v;
                colTipo = t;
                break;
            }
        }

        if (colData == -1 || colValor == -1) {
            throw new RegraDeNegocioException("Não foi possível identificar as colunas de Data e Valor no CSV.");
        }

        List<TransacaoBruta> lista = new ArrayList<>();
        Map<String, Integer> contador = new HashMap<>();

        for (int i = idxCabecalho + 1; i < linhas.size(); i++) {
            List<String> cols = splitCsv(linhas.get(i), separador);
            if (cols.size() <= Math.max(colData, colValor)) continue;

            LocalDate data = parseDataCsv(cols.get(colData));
            BigDecimal valorLido = parseValor(cols.get(colValor));
            if (data == null || valorLido == null || valorLido.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }

            TipoMovimentacao tipo;
            if (colTipo != -1 && colTipo < cols.size() && !cols.get(colTipo).isBlank()) {
                String t = normalizarChave(cols.get(colTipo));
                if (t.startsWith("d") || t.contains("said") || t.contains("deb") || t.contains("pag")) {
                    tipo = TipoMovimentacao.SAIDA;
                } else if (t.startsWith("c") || t.contains("entr") || t.contains("cred") || t.contains("rec")) {
                    tipo = TipoMovimentacao.ENTRADA;
                } else {
                    tipo = valorLido.compareTo(BigDecimal.ZERO) >= 0 ? TipoMovimentacao.ENTRADA : TipoMovimentacao.SAIDA;
                }
            } else {
                tipo = valorLido.compareTo(BigDecimal.ZERO) >= 0 ? TipoMovimentacao.ENTRADA : TipoMovimentacao.SAIDA;
            }

            BigDecimal valorAbs = valorLido.abs().setScale(2, RoundingMode.HALF_UP);
            String descBruta = (colDesc != -1 && colDesc < cols.size()) ? cols.get(colDesc) : "";
            String descricao = escolherDescricao(descBruta, null);

            String chaveBase = data + "|" + tipo + "|" + valorAbs.toPlainString() + "|" + normalizarChave(descricao);
            int seq = contador.merge(chaveBase, 1, Integer::sum);
            String hash = "CSV:" + sha256(chaveBase + "|" + seq);

            lista.add(new TransacaoBruta(hash, data, descricao, valorAbs, tipo));
        }

        if (lista.isEmpty()) {
            throw new RegraDeNegocioException("Nenhum lançamento válido foi encontrado no CSV.");
        }

        return new ResultadoParse("CSV", null, null, null, lista);
    }

    private static String extrairTagOfx(String texto, String tag) {
        Pattern p = Pattern.compile("<" + tag + ">\\s*([^<\\r\\n]+)", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(texto);
        if (m.find()) {
            String valor = m.group(1).trim();
            return valor.isEmpty() ? null : valor;
        }
        return null;
    }

    private static LocalDate parseDataOfx(String raw) {
        if (raw == null) return null;
        String digitos = raw.replaceAll("\\D", "");
        if (digitos.length() < 8) return null;
        try {
            return LocalDate.parse(digitos.substring(0, 8), DateTimeFormatter.BASIC_ISO_DATE);
        } catch (Exception e) {
            return null;
        }
    }

    private static LocalDate parseDataCsv(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String limpo = raw.trim().split("\\s+")[0];
        List<DateTimeFormatter> formatos = List.of(
                DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                DateTimeFormatter.ofPattern("d/M/yyyy"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd"),
                DateTimeFormatter.ofPattern("dd-MM-yyyy"),
                DateTimeFormatter.ofPattern("dd/MM/yy")
        );
        for (DateTimeFormatter fmt : formatos) {
            try {
                return LocalDate.parse(limpo, fmt);
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static BigDecimal parseValor(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String s = raw.trim().replace("R$", "").replace(" ", "");
        boolean negativoParenteses = s.startsWith("(") && s.endsWith(")");
        if (negativoParenteses) {
            s = "-" + s.substring(1, s.length() - 1);
        }
        s = s.replaceAll("[^0-9,.-]", "");
        if (s.isEmpty() || s.equals("-")) return null;

        int ultimaVirgula = s.lastIndexOf(',');
        int ultimoPonto = s.lastIndexOf('.');
        if (ultimaVirgula > ultimoPonto) {
            s = s.replace(".", "").replace(",", ".");
        } else if (ultimoPonto > ultimaVirgula && ultimaVirgula != -1) {
            s = s.replace(",", "");
        }

        try {
            return new BigDecimal(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static char detectarSeparador(String linha) {
        long pv = linha.chars().filter(c -> c == ';').count();
        long vg = linha.chars().filter(c -> c == ',').count();
        return pv >= vg ? ';' : ',';
    }

    private static List<String> splitCsv(String linha, char sep) {
        List<String> out = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean entreAspas = false;
        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i);
            if (c == '"') {
                entreAspas = !entreAspas;
            } else if (c == sep && !entreAspas) {
                out.add(atual.toString().trim());
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }
        out.add(atual.toString().trim());
        return out;
    }

    private static String escolherDescricao(String principal, String secundaria) {
        String escolhida = (principal != null && !principal.isBlank()) ? principal.trim()
                : (secundaria != null && !secundaria.isBlank() ? secundaria.trim() : "Lançamento importado");
        escolhida = escolhida.replaceAll("\\s+", " ");
        return escolhida.length() > 200 ? escolhida.substring(0, 200) : escolhida;
    }

    public static String normalizarChave(String texto) {
        if (texto == null) return "";
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static String sha256(String valor) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            return Integer.toHexString(valor.hashCode());
        }
    }
}