/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

/**
 *
 * @author davit
 */


import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import models.Produto;


public class ProdutoDao {
    
    // Unidades aceitas (RN07). São exatamente os valores gravados no CSV.
    public static final List<String> UNIDADES_VALIDAS = List.of("un", "pacote", "kg", "L");

    // Começo dos códigos gerados pelo sistema (INT-0001)
    private static final String PREFIXO_INTERNO = "INT-";

    // Índices das colunas do lotes.csv usadas na exclusão (RN11)
    private static final int LOTE_ID_PRODUTO = 1;
    private static final int LOTE_SALDO_ATUAL = 5;

    // ---------- Consultas ----------

    /** Todos os produtos, na ordem do arquivo (ordem de cadastro). */
    public List<Produto> listar() {
        List<Produto> produtos = new ArrayList<>();
        for (String[] campos : ArquivoCsv.ler(ArquivoCsv.PRODUTOS)) {
            produtos.add(paraProduto(campos));
        }
        return produtos;
    }

    /** Devolve o produto com esse id, ou null se não existir. */
    public Produto buscarPorId(int id) {
        for (Produto produto : listar()) {
            if (produto.getId() == id) {
                return produto;
            }
        }
        return null;
    }

    /** Devolve o produto com esse código (RF04), ou null se não existir. */
    public Produto buscarPorCodigo(String codigo) {
        if (codigo == null) {
            return null;
        }
        String procurado = codigo.trim();
        for (Produto produto : listar()) {
            if (produto.getCodigo().equals(procurado)) {
                return produto;
            }
        }
        return null;
    }

    /**
     * Busca para o campo "Buscar" da tela: produtos cujo código, nome ou marca
     * contêm o texto, sem diferenciar maiúsculas de minúsculas nem acentos
     * ("acucar" encontra "Açúcar"). Texto vazio devolve todos.
     */
    public List<Produto> buscarPorTexto(String termo) {
        String procurado = normalizar(termo);
        List<Produto> encontrados = new ArrayList<>();
        for (Produto produto : listar()) {
            String alvo = normalizar(produto.getCodigo() + " " + produto.getNome() + " " + produto.getMarca());
            if (alvo.contains(procurado)) {
                encontrados.add(produto);
            }
        }
        return encontrados;
    }

    // ---------- Alterações ----------

    /**
     * Cadastra um produto novo com código de barras. O id informado é ignorado: o
     * DAO define o próximo id livre e o grava no próprio objeto recebido (setId).
     * Código de uso interno de loja (prefixo 20 a 29) é trocado por um código
     * interno (RN03).
     */
    public void cadastrar(Produto produto) {
        List<Produto> produtos;

        validar(produto);
        exigirNaoSerInterno(produto.getCodigo());

        if (usaPrefixoDeLoja(produto.getCodigo())) {
            cadastrarSemCodigo(produto);
            return;
        }

        produtos = listar();
        exigirCodigoUnico(produtos, produto);

        produto.setId(proximoId(produtos));
        produtos.add(produto);
        gravar(produtos);
    }

    /**
     * Cadastra um produto sem código de barras (RF03). O código informado é
     * ignorado: o DAO gera o próximo código interno e o grava no objeto recebido.
     */
    public void cadastrarSemCodigo(Produto produto) {
        List<Produto> produtos;

        validarDados(produto);

        produtos = listar();
        produto.setId(proximoId(produtos));
        produto.setCodigo(gerarCodigoInterno(produtos));
        produtos.add(produto);
        gravar(produtos);
    }

    /** Atualiza o produto que tem o mesmo id do objeto recebido. */
    public void atualizar(Produto produto) {
        List<Produto> produtos;
        int posicao;

        validarDados(produto);

        produtos = listar();
        posicao = posicaoDoId(produtos, produto.getId());
        if (posicao < 0) {
            throw new IllegalArgumentException("Produto não encontrado.");
        }
        produto.validarCodigo();

        // As regras abaixo só valem quando o código mudou
        if (!produto.getCodigo().equals(produtos.get(posicao).getCodigo())) {
            exigirNaoSerInterno(produto.getCodigo());
            if (usaPrefixoDeLoja(produto.getCodigo())) {
                atualizarSemCodigo(produto);
                return;
            }
        }
        exigirCodigoUnico(produtos, produto);

        produtos.set(posicao, produto);
        gravar(produtos);
    }

    /**
     * Atualiza um produto que fica sem código de barras. Se ele já tem código
     * interno, o código é mantido; se não tem, um novo é gerado.
     */
    public void atualizarSemCodigo(Produto produto) {
        List<Produto> produtos;
        int posicao;
        String codigoAnterior;

        validarDados(produto);

        produtos = listar();
        posicao = posicaoDoId(produtos, produto.getId());
        if (posicao < 0) {
            throw new IllegalArgumentException("Produto não encontrado.");
        }

        codigoAnterior = produtos.get(posicao).getCodigo();
        if (codigoInterno(codigoAnterior)) {
            produto.setCodigo(codigoAnterior);
        } else {
            produto.setCodigo(gerarCodigoInterno(produtos));
        }

        produtos.set(posicao, produto);
        gravar(produtos);
    }

    // ---------- Códigos ----------

    /** Verdadeiro para os códigos gerados pelo sistema (INT-0001). */
    public static boolean codigoInterno(String codigo) {
        return codigo != null && codigo.startsWith(PREFIXO_INTERNO);
    }

    /**
     * Atalho para digitar um código interno: "i2" ou "i02" viram "INT-0002".
     * Devolve null quando o texto não é "i" seguido de número.
     */
    public static String codigoInternoPeloNumero(String digitado) {
        if (!digitado.matches("(?i)i(n(t-?)?)?\\d{1,6}")) {
            return null;
        }
        return String.format("%s%04d", PREFIXO_INTERNO, Integer.parseInt(digitado.replaceAll("\\D", "")));
    }

    /** Verdadeiro para códigos de barras de uso interno de loja: prefixo 20 a 29 (RN03). */
    public static boolean usaPrefixoDeLoja(String codigo) {
        return codigo != null && codigo.trim().matches("2\\d{7}|2\\d{12}");
    }

    /**
     * Exclui o produto, desde que não tenha lotes com saldo (RN11).
     * Lotes com saldo zero continuam no histórico.
     */
    public void excluir(int id) {
        List<Produto> produtos = listar();
        int posicao = posicaoDoId(produtos, id);
        if (posicao < 0) {
            throw new IllegalArgumentException("Produto não encontrado.");
        }
        if (temLoteComSaldo(id)) {
            throw new IllegalStateException("Este produto possui lotes com saldo e não pode ser excluído.");
        }

        // Guarda o código interno do produto excluído para ele não ser reaproveitado
        if (codigoInterno(produtos.get(posicao).getCodigo())) {
            registrarCodigoUsado(numeroDoCodigo(produtos.get(posicao).getCodigo()));
        }

        produtos.remove(posicao);
        gravar(produtos);
    }

    // ---------- Apoio ----------

    private void validar(Produto produto) {
        validarDados(produto);

        // RN02: 8 ou 13 dígitos e dígito verificador correto (ou código interno)
        produto.validarCodigo();
    }

    // Confere tudo, menos o código
    private void validarDados(Produto produto) {
        if (produto == null) {
            throw new IllegalArgumentException("Produto inválido.");
        }

        // Remove espaços sobrando antes de validar e gravar
        produto.setCodigo(limpar(produto.getCodigo()));
        produto.setNome(limpar(produto.getNome()));
        produto.setConteudo(limpar(produto.getConteudo()));
        produto.setMarca(limpar(produto.getMarca()));

        if (produto.getNome().isEmpty()) {
            throw new IllegalArgumentException("O nome do produto é obrigatório.");
        }
        if (!UNIDADES_VALIDAS.contains(produto.getUnidadeMedida())) {
            throw new IllegalArgumentException("Unidade de medida inválida. Use: un, pacote, kg ou L.");
        }

        validarTexto("nome", produto.getNome());
        validarTexto("conteúdo", produto.getConteudo());
        validarTexto("marca", produto.getMarca());
    }

    // O código interno só pode ser criado pelo sistema, nunca digitado
    private void exigirNaoSerInterno(String codigo) {
        if (codigoInterno(codigo)) {
            throw new IllegalArgumentException(
                    "O código interno é gerado pelo sistema. Marque \"Sem código de barras\".");
        }
    }

    /**
     * Gera o próximo código interno (RN04): um a mais que o maior número já usado,
     * considerando o codigos_internos.csv e os produtos cadastrados. O número é
     * registrado antes de ser entregue, por isso nunca se repete.
     */
    private String gerarCodigoInterno(List<Produto> produtos) {
        int maior = ArquivoCsv.proximoId(ArquivoCsv.ler(ArquivoCsv.CODIGOS_INTERNOS)) - 1;

        for (Produto produto : produtos) {
            if (codigoInterno(produto.getCodigo())) {
                maior = Math.max(maior, numeroDoCodigo(produto.getCodigo()));
            }
        }

        registrarCodigoUsado(maior + 1);
        return String.format("%s%04d", PREFIXO_INTERNO, maior + 1);
    }

    private void registrarCodigoUsado(int numero) {
        List<String[]> usados = ArquivoCsv.ler(ArquivoCsv.CODIGOS_INTERNOS);

        usados.add(new String[] {String.valueOf(numero)});
        ArquivoCsv.gravar(ArquivoCsv.CODIGOS_INTERNOS, usados);
    }

    private int numeroDoCodigo(String codigo) {
        return Integer.parseInt(codigo.substring(PREFIXO_INTERNO.length()));
    }

    private void validarTexto(String campo, String valor) {
        try {
            ArquivoCsv.validarCampo(valor);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "O campo " + campo + " não pode conter ponto e vírgula (;) nem quebra de linha.");
        }
    }

    // RN04: o código de cada produto é único
    private void exigirCodigoUnico(List<Produto> produtos, Produto produto) {
        for (Produto existente : produtos) {
            if (existente.getCodigo().equals(produto.getCodigo()) && existente.getId() != produto.getId()) {
                throw new IllegalArgumentException(
                        "Já existe um produto cadastrado com o código " + produto.getCodigo() + ".");
            }
        }
    }

    /**
     * Próximo id livre. Considera também os ids de produto que aparecem em lotes.csv,
     * para que o id de um produto excluído (que pode ter lotes no histórico) nunca
     * seja reaproveitado por outro produto.
     */
    private int proximoId(List<Produto> produtos) {
        int maior = 0;
        for (Produto produto : produtos) {
            maior = Math.max(maior, produto.getId());
        }
        for (String[] lote : ArquivoCsv.ler(ArquivoCsv.LOTES)) {
            maior = Math.max(maior, Integer.parseInt(lote[LOTE_ID_PRODUTO]));
        }
        return maior + 1;
    }

    private boolean temLoteComSaldo(int idProduto) {
        for (String[] lote : ArquivoCsv.ler(ArquivoCsv.LOTES)) {
            boolean doProduto = Integer.parseInt(lote[LOTE_ID_PRODUTO]) == idProduto;
            if (doProduto && new BigDecimal(lote[LOTE_SALDO_ATUAL]).signum() > 0) {
                return true;
            }
        }
        return false;
    }

    private int posicaoDoId(List<Produto> produtos, int id) {
        for (int i = 0; i < produtos.size(); i++) {
            if (produtos.get(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }

    private void gravar(List<Produto> produtos) {
        List<String[]> linhas = new ArrayList<>();
        for (Produto produto : produtos) {
            linhas.add(paraLinha(produto));
        }
        ArquivoCsv.gravar(ArquivoCsv.PRODUTOS, linhas);
    }

    // Colunas: id;codigo;nome;conteudo;marca;unidadeMedida
    private Produto paraProduto(String[] campos) {
        return new Produto(Integer.parseInt(campos[0]), campos[1], campos[2], campos[3], campos[4], campos[5]);
    }

    private String[] paraLinha(Produto produto) {
        return new String[] {
            String.valueOf(produto.getId()),
            produto.getCodigo(),
            produto.getNome(),
            produto.getConteudo(),
            produto.getMarca(),
            produto.getUnidadeMedida()
        };
    }

    private String limpar(String texto) {
        return texto == null ? "" : texto.trim();
    }

    // Minúsculas e sem acentos, para a busca por texto
    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .trim();
    }
    
}
