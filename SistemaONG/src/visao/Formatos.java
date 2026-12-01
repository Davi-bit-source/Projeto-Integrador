package visao;

import java.text.Normalizer;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import models.Produto;


/**
 * Conversões de texto usadas pelas telas (datas, quantidades e produtos).
 */
public final class Formatos {
    
    
    
    public static String semAcentos(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
    }

    // STRICT recusa datas que não existem, como 31/02/2026
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private Formatos() {
        // Classe utilitária: não deve ser instanciada
    }

    /** Converte dd/mm/aaaa em data. O nome do campo aparece na mensagem de erro. */
    public static LocalDate lerData(String texto, String campo) {
        try {
            return LocalDate.parse(texto.trim(), DATA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Informe uma " + campo + " válida (dd/mm/aaaa).");
        }
    }

    public static String data(LocalDate data) {
        return data.format(DATA);
    }

    /**
     * Converte o texto em quantidade. A vírgula é o separador decimal; o ponto só
     * é aceito com uma ou duas casas, para "1.000" não virar 1 sem querer.
     */
    public static BigDecimal lerQuantidade(String texto) {
        String limpo = texto.trim();

        if (!limpo.matches("\\d+(,\\d+)?|\\d+\\.\\d{1,2}")) {
            throw new IllegalArgumentException(
                    "Informe uma quantidade válida. Exemplos: 5 ou 1,5 (sem ponto de milhar).");
        }
        return new BigDecimal(limpo.replace(',', '.'));
    }

    public static String quantidade(BigDecimal quantidade) {
        return quantidade.toPlainString().replace('.', ',');
    }

    /** Texto do produto nas caixas de seleção. */
    public static String produto(Produto produto) {
        String texto = produto.getNome();

        if (!produto.getConteudo().isEmpty()) {
            texto += " - " + produto.getConteudo();
        }
        if (!produto.getMarca().isEmpty()) {
            texto += " - " + produto.getMarca();
        }
        return texto + " (" + produto.getUnidadeMedida() + ")";
    }

}
