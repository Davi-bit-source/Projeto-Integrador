package dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.Doacao;
import models.Lote;
import models.Produto;


public class LoteDao {

    // Colunas: id;idProduto;idDoacao;dataValidade;quantidadeInicial;saldoAtual
    private static final int ID = 0;
    private static final int ID_PRODUTO = 1;
    private static final int ID_DOACAO = 2;
    private static final int DATA_VALIDADE = 3;
    private static final int QUANTIDADE_INICIAL = 4;
    private static final int SALDO_ATUAL = 5;

    // Unidades contáveis só aceitam números inteiros (RN07)
    private static final List<String> UNIDADES_INTEIRAS = List.of("un", "pacote");

    // ---------- Consultas ----------

    /** Todos os lotes, na ordem do arquivo, inclusive os que já estão com saldo zero. */
    public List<Lote> listar() {
        List<Lote> lotes = new ArrayList<>();

        for (Doacao doacao : carregarDoacoes()) {
            lotes.addAll(doacao.getLotes());
        }
        lotes.sort(Comparator.comparingInt(Lote::getId));
        return lotes;
    }

    /** Devolve o lote com esse id, ou null se não existir. */
    public Lote buscarPorId(int id) {
        for (Lote lote : listar()) {
            if (lote.getId() == id) {
                return lote;
            }
        }
        return null;
    }

    /** Lotes com saldo (consulta de estoque, RF10), do que vence primeiro ao último. */
    public List<Lote> listarComSaldo() {
        List<Lote> encontrados = new ArrayList<>();

        for (Lote lote : listar()) {
            if (lote.getSaldoAtual().signum() > 0) {
                encontrados.add(lote);
            }
        }
        ordenarPorValidade(encontrados);
        return encontrados;
    }

    /**
     * Lotes do produto que podem ser distribuídos (com saldo e não vencidos), na
     * ordem FEFO (RN01 e RN08). O primeiro da lista é o que deve sair primeiro.
     */
    public List<Lote> listarDisponiveisPorProduto(int idProduto) {
        List<Lote> encontrados = new ArrayList<>();

        for (Lote lote : listar()) {
            if (lote.getProduto().getId() == idProduto && lote.estaDisponivel()) {
                encontrados.add(lote);
            }
        }
        ordenarPorValidade(encontrados);
        return encontrados;
    }

    /** Soma do saldo dos lotes não vencidos do produto (RN08). */
    public BigDecimal calcularSaldoDisponivel(int idProduto) {
        BigDecimal total = BigDecimal.ZERO;

        for (Lote lote : listarDisponiveisPorProduto(idProduto)) {
            total = total.add(lote.getSaldoAtual());
        }
        return total;
    }

    /** Lotes vencidos que ainda têm saldo e precisam ser descartados (RF12). */
    public List<Lote> listarVencidos() {
        List<Lote> encontrados = new ArrayList<>();

        for (Lote lote : listarComSaldo()) {
            if (lote.estaVencido()) {
                encontrados.add(lote);
            }
        }
        return encontrados;
    }

    /** Lotes em alerta: não vencidos e faltando "dias" ou menos para vencer (RN09). */
    public List<Lote> listarProximosDoVencimento(int dias) {
        List<Lote> encontrados = new ArrayList<>();

        for (Lote lote : listarComSaldo()) {
            if (!lote.estaVencido() && lote.diasParaVencer() <= dias) {
                encontrados.add(lote);
            }
        }
        return encontrados;
    }

    // ---------- Apoio (usado pelos outros DAOs) ----------

    /**
     * Lê doacoes.csv, lotes.csv e produtos.csv e devolve as doações já com os seus
     * lotes, cada lote ligado ao produto e à doação.
     */
    List<Doacao> carregarDoacoes() {
        Map<Integer, Produto> produtos = new LinkedHashMap<>();
        Map<Integer, Doacao> doacoes = new LinkedHashMap<>();
        Doacao doacao;
        Produto produto;
        Lote lote;
        int id;
        int idProduto;
        int idDoacao;

        for (Produto cadastrado : new ProdutoDao().listar()) {
            produtos.put(cadastrado.getId(), cadastrado);
        }

        for (String[] campos : ArquivoCsv.ler(ArquivoCsv.DOACOES)) {
            id = Integer.parseInt(campos[0]);
            doacoes.put(id, new Doacao(id, lerData(campos[1], ArquivoCsv.DOACOES)));
        }

        for (String[] campos : ArquivoCsv.ler(ArquivoCsv.LOTES)) {
            id = Integer.parseInt(campos[ID]);
            idProduto = Integer.parseInt(campos[ID_PRODUTO]);
            idDoacao = Integer.parseInt(campos[ID_DOACAO]);

            doacao = doacoes.get(idDoacao);
            if (doacao == null) {
                throw new IllegalStateException(
                        "O lote " + id + " aponta para a doação " + idDoacao + ", que não existe.");
            }

            // Um produto excluído pode ter lotes sem saldo no histórico (RN11)
            produto = produtos.get(idProduto);
            if (produto == null) {
                produto = new Produto(idProduto, "", "Produto excluído", "", "", "");
            }

            lote = new Lote(id, lerData(campos[DATA_VALIDADE], ArquivoCsv.LOTES),
                    new BigDecimal(campos[QUANTIDADE_INICIAL]), produto);
            lote.setSaldoAtual(new BigDecimal(campos[SALDO_ATUAL]));
            doacao.adicionarLote(lote);
        }

        return new ArrayList<>(doacoes.values());
    }

    /** Reescreve o lotes.csv. A lista precisa ter todos os lotes. */
    void gravar(List<Lote> lotes) {
        List<String[]> linhas = new ArrayList<>();

        for (Lote lote : lotes) {
            linhas.add(paraLinha(lote.getId(), lote.getDoacao().getId(), lote));
        }
        ArquivoCsv.gravar(ArquivoCsv.LOTES, linhas);
    }

    String[] paraLinha(int id, int idDoacao, Lote lote) {
        return new String[] {
            String.valueOf(id),
            String.valueOf(lote.getProduto().getId()),
            String.valueOf(idDoacao),
            lote.getDataValidade().toString(),
            lote.getQuantidadeInicial().toPlainString(),
            lote.getSaldoAtual().toPlainString()
        };
    }

    // RN07: maior que zero; "un" e "pacote" não aceitam casas decimais
    static void validarQuantidade(BigDecimal quantidade, Produto produto) {
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
        if (UNIDADES_INTEIRAS.contains(produto.getUnidadeMedida())
                && quantidade.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("A quantidade de " + produto.getNome()
                    + " deve ser um número inteiro (unidade: " + produto.getUnidadeMedida() + ").");
        }
    }

    // As datas são gravadas no formato aaaa-mm-dd
    static LocalDate lerData(String texto, String nomeArquivo) {
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            throw new IllegalStateException("Data inválida em " + nomeArquivo + ": " + texto);
        }
    }

    private void ordenarPorValidade(List<Lote> lotes) {
        lotes.sort(Comparator.comparing(Lote::getDataValidade).thenComparingInt(Lote::getId));
    }

}
