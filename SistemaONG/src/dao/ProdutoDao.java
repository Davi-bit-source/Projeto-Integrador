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
     * Cadastra um produto novo. O id informado é ignorado: o DAO define o
     * próximo id livre e o grava no próprio objeto recebido (setId).
     */
    public void cadastrar(Produto produto) {
        validar(produto);

        List<Produto> produtos = listar();
        exigirCodigoUnico(produtos, produto);

        produto.setId(proximoId(produtos));
        produtos.add(produto);
        gravar(produtos);
    }

    /** Atualiza o produto que tem o mesmo id do objeto recebido. */
    public void atualizar(Produto produto) {
        validar(produto);

        List<Produto> produtos = listar();
        int posicao = posicaoDoId(produtos, produto.getId());
        if (posicao < 0) {
            throw new IllegalArgumentException("Produto não encontrado.");
        }
        exigirCodigoUnico(produtos, produto);

        produtos.set(posicao, produto);
        gravar(produtos);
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

        produtos.remove(posicao);
        gravar(produtos);
    }

    // ---------- Apoio ----------

    private void validar(Produto produto) {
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

        // RN02: 8 ou 13 dígitos e dígito verificador correto
        produto.validarCodigo();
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
