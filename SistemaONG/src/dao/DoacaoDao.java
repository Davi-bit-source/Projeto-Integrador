package dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.Doacao;
import models.Lote;
import models.Produto;
import models.RelatorioPeriodo;
import models.ResumoProduto;


public class DoacaoDao {

    // Validade além disso é tratada como erro de digitação
    private static final int ANOS_MAXIMOS_VALIDADE = 10;

    private final LoteDao loteDao = new LoteDao();
    private final ProdutoDao produtoDao = new ProdutoDao();

    // ---------- Consultas ----------

    /** Todas as doações com os seus lotes, na ordem de cadastro. */
    public List<Doacao> listar() {
        return loteDao.carregarDoacoes();
    }

    /** Devolve a doação com esse id, ou null se não existir. */
    public Doacao buscarPorId(int id) {
        for (Doacao doacao : listar()) {
            if (doacao.getId() == id) {
                return doacao;
            }
        }
        return null;
    }
    
    
    // ---------- Relatórios ----------
    
    
    /**
     * Relatório de arrecadação (RF15): as doações recebidas entre as duas datas,
     * inclusive (RN12), com a quantidade total arrecadada de cada produto. Conta
     * a quantidade que entrou, e não o saldo que ainda resta nos lotes.
     */
    
    
    public RelatorioPeriodo gerarRelatorio(LocalDate dataInicio, LocalDate dataFim) {
        RelatorioPeriodo relatorio = new RelatorioPeriodo(dataInicio, dataFim);
        Map<Integer, ResumoProduto> resumos = new LinkedHashMap<>();
        int idProduto;

        for (Doacao doacao : listar()) {
            if (!relatorio.contem(doacao.getDataRecebimento())) {
                continue;
            }
            relatorio.contarRegistro();

            for (Lote lote : doacao.getLotes()) {
                idProduto = lote.getProduto().getId();
                resumos.computeIfAbsent(idProduto, id -> new ResumoProduto(lote.getProduto()))
                        .somar(lote.getQuantidadeInicial());
            }
        }

        relatorio.definirLinhas(resumos.values());
        return relatorio;
    }
    
    /**
     * Quantidades de um produto em cada doação do período, uma por doação (RF16).
     * Se a mesma doação trouxe vários lotes do produto, eles são somados.
     */
    
    
    public List<BigDecimal> listarQuantidadesPorDoacao(int idProduto,
            LocalDate dataInicio, LocalDate dataFim) {
        RelatorioPeriodo periodo = new RelatorioPeriodo(dataInicio, dataFim);
        List<BigDecimal> quantidades = new ArrayList<>();
        BigDecimal total;
        boolean achou;

        for (Doacao doacao : listar()) {
            if (!periodo.contem(doacao.getDataRecebimento())) {
                continue;
            }
            total = BigDecimal.ZERO;
            achou = false;

            for (Lote lote : doacao.getLotes()) {
                if (lote.getProduto().getId() == idProduto) {
                    total = total.add(lote.getQuantidadeInicial());
                    achou = true;
                }
            }
            if (achou) {
                quantidades.add(total);
            }
        }
        return quantidades;
    }
    
    // ---------- Alterações ----------

    /**
     * Registra uma doação nova com todos os seus lotes (RF05). Os ids informados
     * são ignorados: o DAO define os próximos ids livres e os grava nos próprios
     * objetos recebidos.
     */
    public void registrar(Doacao doacao) {
        List<String[]> doacoes;
        List<String[]> lotes;
        int idDoacao;
        int idLote;
        int primeiroIdLote;

        validar(doacao);

        doacoes = ArquivoCsv.ler(ArquivoCsv.DOACOES);
        lotes = ArquivoCsv.ler(ArquivoCsv.LOTES);
        idDoacao = ArquivoCsv.proximoId(doacoes);
        primeiroIdLote = ArquivoCsv.proximoId(lotes);

        doacoes.add(new String[] {String.valueOf(idDoacao), doacao.getDataRecebimento().toString()});

        // Um lote novo começa com o saldo igual à quantidade recebida
        idLote = primeiroIdLote;
        for (Lote lote : doacao.getLotes()) {
            lote.setSaldoAtual(lote.getQuantidadeInicial());
            lotes.add(loteDao.paraLinha(idLote, idDoacao, lote));
            idLote++;
        }

        ArquivoCsv.gravar(ArquivoCsv.DOACOES, doacoes);
        ArquivoCsv.gravar(ArquivoCsv.LOTES, lotes);

        // Os objetos só recebem os ids depois que tudo foi gravado
        doacao.setId(idDoacao);
        idLote = primeiroIdLote;
        for (Lote lote : doacao.getLotes()) {
            lote.setId(idLote);
            lote.setDoacao(doacao);
            idLote++;
        }
    }

    /**
     * Confere um lote antes de entrar no estoque (RN05, RN06 e RN07). A tela usa
     * este método ao adicionar o item, e o registrar() confere de novo.
     */
    public void validarItem(Lote lote) {
        Produto produto;

        if (lote == null || lote.getProduto() == null) {
            throw new IllegalArgumentException("Todo lote deve ter um produto.");
        }

        // RN05: o produto precisa estar cadastrado
        produto = produtoDao.buscarPorId(lote.getProduto().getId());
        if (produto == null) {
            throw new IllegalArgumentException("Produto não cadastrado.");
        }

        // RN06: não entra no estoque o que já está vencido
        if (lote.getDataValidade() == null) {
            throw new IllegalArgumentException("A data de validade é obrigatória.");
        }
        if (lote.getDataValidade().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "O produto " + produto.getNome() + " está vencido e não pode entrar no estoque.");
        }
        if (lote.getDataValidade().isAfter(LocalDate.now().plusYears(ANOS_MAXIMOS_VALIDADE))) {
            throw new IllegalArgumentException("Confira a data de validade: ela passa de "
                    + ANOS_MAXIMOS_VALIDADE + " anos a partir de hoje.");
        }

        LoteDao.validarQuantidade(lote.getQuantidadeInicial(), produto);
    }

    // ---------- Apoio ----------

    // Confere tudo antes de gravar qualquer coisa
    private void validar(Doacao doacao) {
        if (doacao == null) {
            throw new IllegalArgumentException("Doação inválida.");
        }
        if (doacao.getDataRecebimento() == null) {
            throw new IllegalArgumentException("A data da doação é obrigatória.");
        }
        if (doacao.getLotes().isEmpty()) {
            throw new IllegalArgumentException("Adicione pelo menos um item à doação.");
        }

        for (Lote lote : doacao.getLotes()) {
            validarItem(lote);
        }
    }

}
