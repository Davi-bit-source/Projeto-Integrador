package dao;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.Distribuicao;
import models.ItemDistribuicao;
import models.Lote;
import models.Produto;


public class DistribuicaoDao {

    private final LoteDao loteDao = new LoteDao();

    // ---------- Consultas ----------

    /** Todas as distribuições com os seus itens, na ordem de cadastro. */
    public List<Distribuicao> listar() {
        Map<Integer, Distribuicao> distribuicoes = new LinkedHashMap<>();
        Map<Integer, Lote> lotes = lotesPorId(loteDao.listar());
        Distribuicao distribuicao;
        Lote lote;
        int id;
        int idDistribuicao;
        int idLote;

        // Colunas: id;dataDistribuicao
        for (String[] campos : ArquivoCsv.ler(ArquivoCsv.DISTRIBUICOES)) {
            id = Integer.parseInt(campos[0]);
            distribuicoes.put(id, new Distribuicao(id,
                    LoteDao.lerData(campos[1], ArquivoCsv.DISTRIBUICOES)));
        }

        // Colunas: id;idDistribuicao;idLote;quantidade
        for (String[] campos : ArquivoCsv.ler(ArquivoCsv.ITENS_DISTRIBUICAO)) {
            id = Integer.parseInt(campos[0]);
            idDistribuicao = Integer.parseInt(campos[1]);
            idLote = Integer.parseInt(campos[2]);

            distribuicao = distribuicoes.get(idDistribuicao);
            lote = lotes.get(idLote);
            if (distribuicao == null || lote == null) {
                throw new IllegalStateException("O item " + id + " de " + ArquivoCsv.ITENS_DISTRIBUICAO
                        + " aponta para um registro que não existe.");
            }
            distribuicao.adicionarItem(new ItemDistribuicao(id, new BigDecimal(campos[3]), lote));
        }

        return new ArrayList<>(distribuicoes.values());
    }

    /** Devolve a distribuição com esse id, ou null se não existir. */
    public Distribuicao buscarPorId(int id) {
        for (Distribuicao distribuicao : listar()) {
            if (distribuicao.getId() == id) {
                return distribuicao;
            }
        }
        return null;
    }

    // ---------- FEFO ----------

    /**
     * Monta os itens de saída de um produto pela regra FEFO (RN01): tira primeiro
     * do lote que vence antes e só passa para o seguinte quando ele não é
     * suficiente. Lotes vencidos não entram (RN08). Nada é gravado aqui.
     */
    public List<ItemDistribuicao> montarItensFefo(int idProduto, BigDecimal quantidade) {
        List<ItemDistribuicao> itens = new ArrayList<>();
        Produto produto = new ProdutoDao().buscarPorId(idProduto);
        BigDecimal disponivel;
        BigDecimal restante;
        BigDecimal retirada;

        if (produto == null) {
            throw new IllegalArgumentException("Produto não cadastrado.");
        }
        LoteDao.validarQuantidade(quantidade, produto);

        disponivel = loteDao.calcularSaldoDisponivel(idProduto);
        if (quantidade.compareTo(disponivel) > 0) {
            throw new IllegalStateException("Saldo insuficiente de " + produto.getNome()
                    + ". Disponível: " + disponivel.toPlainString().replace('.', ',')
                    + " " + produto.getUnidadeMedida() + ".");
        }

        restante = quantidade;
        for (Lote lote : loteDao.listarDisponiveisPorProduto(idProduto)) {
            if (restante.signum() == 0) {
                break;
            }
            // A menor quantidade entre o que falta e o que o lote tem
            retirada = restante.min(lote.getSaldoAtual());
            itens.add(new ItemDistribuicao(0, retirada, lote));
            restante = restante.subtract(retirada);
        }
        return itens;
    }

    // ---------- Alterações ----------

    /**
     * Registra uma distribuição nova (RF07): baixa o saldo dos lotes e grava a
     * distribuição e os itens. Os ids informados são ignorados. Se algum item for
     * inválido, nada é gravado.
     */
    public void registrar(Distribuicao distribuicao) {
        List<Lote> todosLotes;
        Map<Integer, Lote> lotes;
        Distribuicao conferida;
        List<String[]> distribuicoes;
        List<String[]> itens;
        Lote lote;
        int idDistribuicao;
        int idItem;
        int primeiroIdItem;

        validar(distribuicao);

        // Usa os saldos que estão no arquivo, e não os dos objetos recebidos
        todosLotes = loteDao.listar();
        lotes = lotesPorId(todosLotes);
        conferida = new Distribuicao(0, distribuicao.getDataDistribuicao());

        for (ItemDistribuicao item : distribuicao.getItens()) {
            lote = lotes.get(item.getLote().getId());
            if (lote == null) {
                throw new IllegalArgumentException("Lote não encontrado.");
            }
            LoteDao.validarQuantidade(item.getQuantidade(), lote.getProduto());
            conferida.adicionarItem(new ItemDistribuicao(0, item.getQuantidade(), lote));
        }

        // Confere validade e saldo (RN08 e RN10) e dá baixa nos lotes
        conferida.efetivar();

        distribuicoes = ArquivoCsv.ler(ArquivoCsv.DISTRIBUICOES);
        itens = ArquivoCsv.ler(ArquivoCsv.ITENS_DISTRIBUICAO);
        idDistribuicao = ArquivoCsv.proximoId(distribuicoes);
        primeiroIdItem = ArquivoCsv.proximoId(itens);

        distribuicoes.add(new String[] {
            String.valueOf(idDistribuicao),
            distribuicao.getDataDistribuicao().toString()
        });

        idItem = primeiroIdItem;
        for (ItemDistribuicao item : conferida.getItens()) {
            itens.add(new String[] {
                String.valueOf(idItem),
                String.valueOf(idDistribuicao),
                String.valueOf(item.getLote().getId()),
                item.getQuantidade().toPlainString()
            });
            idItem++;
        }

        ArquivoCsv.gravar(ArquivoCsv.DISTRIBUICOES, distribuicoes);
        ArquivoCsv.gravar(ArquivoCsv.ITENS_DISTRIBUICAO, itens);
        loteDao.gravar(todosLotes);

        // Os objetos recebidos só são atualizados depois que tudo foi gravado
        distribuicao.setId(idDistribuicao);
        idItem = primeiroIdItem;
        for (ItemDistribuicao item : distribuicao.getItens()) {
            item.setId(idItem);
            item.setLote(lotes.get(item.getLote().getId()));
            idItem++;
        }
    }

    // ---------- Apoio ----------

    private void validar(Distribuicao distribuicao) {
        if (distribuicao == null) {
            throw new IllegalArgumentException("Distribuição inválida.");
        }
        if (distribuicao.getDataDistribuicao() == null) {
            throw new IllegalArgumentException("A data da distribuição é obrigatória.");
        }
        if (distribuicao.getItens().isEmpty()) {
            throw new IllegalArgumentException("Adicione pelo menos um item à distribuição.");
        }
        for (ItemDistribuicao item : distribuicao.getItens()) {
            if (item == null || item.getLote() == null) {
                throw new IllegalArgumentException("Todo item deve ter um lote.");
            }
        }
    }

    private Map<Integer, Lote> lotesPorId(List<Lote> lotes) {
        Map<Integer, Lote> porId = new LinkedHashMap<>();

        for (Lote lote : lotes) {
            porId.put(lote.getId(), lote);
        }
        return porId;
    }

}
