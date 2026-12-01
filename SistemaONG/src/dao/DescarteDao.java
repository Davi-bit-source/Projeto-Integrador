package dao;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.Descarte;
import models.ItemDescarte;
import models.Lote;


public class DescarteDao {

    // Motivos aceitos. São os mesmos textos da caixa de seleção da TelaDescarte.
    public static final String MOTIVO_VENCIDO = "Vencido";
    public static final String MOTIVO_IMPROPRIO = "Impróprio para consumo";
    public static final List<String> MOTIVOS_VALIDOS = List.of(MOTIVO_VENCIDO, MOTIVO_IMPROPRIO);

    private final LoteDao loteDao = new LoteDao();

    // ---------- Consultas ----------

    /** Todos os descartes com os seus itens, na ordem de cadastro. */
    public List<Descarte> listar() {
        Map<Integer, Descarte> descartes = new LinkedHashMap<>();
        Map<Integer, Lote> lotes = lotesPorId(loteDao.listar());
        Descarte descarte;
        Lote lote;
        int id;
        int idDescarte;
        int idLote;

        // Colunas: id;dataDescarte;motivo
        for (String[] campos : ArquivoCsv.ler(ArquivoCsv.DESCARTES)) {
            id = Integer.parseInt(campos[0]);
            descartes.put(id, new Descarte(id,
                    LoteDao.lerData(campos[1], ArquivoCsv.DESCARTES), campos[2]));
        }

        // Colunas: id;idDescarte;idLote;quantidade
        for (String[] campos : ArquivoCsv.ler(ArquivoCsv.ITENS_DESCARTE)) {
            id = Integer.parseInt(campos[0]);
            idDescarte = Integer.parseInt(campos[1]);
            idLote = Integer.parseInt(campos[2]);

            descarte = descartes.get(idDescarte);
            lote = lotes.get(idLote);
            if (descarte == null || lote == null) {
                throw new IllegalStateException("O item " + id + " de " + ArquivoCsv.ITENS_DESCARTE
                        + " aponta para um registro que não existe.");
            }
            descarte.adicionarItem(new ItemDescarte(id, new BigDecimal(campos[3]), lote));
        }

        return new ArrayList<>(descartes.values());
    }

    /** Devolve o descarte com esse id, ou null se não existir. */
    public Descarte buscarPorId(int id) {
        for (Descarte descarte : listar()) {
            if (descarte.getId() == id) {
                return descarte;
            }
        }
        return null;
    }

    // ---------- Alterações ----------

    /**
     * Registra um descarte novo (RF13): baixa o saldo dos lotes e grava o
     * descarte e os itens. Os ids informados são ignorados. Se algum item for
     * inválido, nada é gravado.
     */
    public void registrar(Descarte descarte) {
        List<Lote> todosLotes;
        Map<Integer, Lote> lotes;
        Descarte conferido;
        List<String[]> descartes;
        List<String[]> itens;
        Lote lote;
        int idDescarte;
        int idItem;
        int primeiroIdItem;

        validar(descarte);

        // Usa os saldos que estão no arquivo, e não os dos objetos recebidos
        todosLotes = loteDao.listar();
        lotes = lotesPorId(todosLotes);
        conferido = new Descarte(0, descarte.getDataDescarte(), descarte.getMotivo());

        for (ItemDescarte item : descarte.getItens()) {
            lote = lotes.get(item.getLote().getId());
            if (lote == null) {
                throw new IllegalArgumentException("Lote não encontrado.");
            }
            LoteDao.validarQuantidade(item.getQuantidade(), lote.getProduto());
            validarMotivoDoLote(descarte.getMotivo(), lote);
            conferido.adicionarItem(new ItemDescarte(0, item.getQuantidade(), lote));
        }

        // Confere o saldo e dá baixa nos lotes
        conferido.efetivar();

        descartes = ArquivoCsv.ler(ArquivoCsv.DESCARTES);
        itens = ArquivoCsv.ler(ArquivoCsv.ITENS_DESCARTE);
        idDescarte = ArquivoCsv.proximoId(descartes);
        primeiroIdItem = ArquivoCsv.proximoId(itens);

        descartes.add(new String[] {
            String.valueOf(idDescarte),
            descarte.getDataDescarte().toString(),
            descarte.getMotivo()
        });

        idItem = primeiroIdItem;
        for (ItemDescarte item : conferido.getItens()) {
            itens.add(new String[] {
                String.valueOf(idItem),
                String.valueOf(idDescarte),
                String.valueOf(item.getLote().getId()),
                item.getQuantidade().toPlainString()
            });
            idItem++;
        }

        ArquivoCsv.gravar(ArquivoCsv.DESCARTES, descartes);
        ArquivoCsv.gravar(ArquivoCsv.ITENS_DESCARTE, itens);
        loteDao.gravar(todosLotes);

        // Os objetos recebidos só são atualizados depois que tudo foi gravado
        descarte.setId(idDescarte);
        idItem = primeiroIdItem;
        for (ItemDescarte item : descarte.getItens()) {
            item.setId(idItem);
            item.setLote(lotes.get(item.getLote().getId()));
            idItem++;
        }
    }
    
    public void validarItem(Lote lote, String motivo, BigDecimal quantidade) {
        if (lote == null) {
            throw new IllegalArgumentException("Selecione um lote.");
        }
        if (motivo == null || !MOTIVOS_VALIDOS.contains(motivo)) {
            throw new IllegalArgumentException(
                    "Motivo inválido. Use: " + String.join(" ou ", MOTIVOS_VALIDOS) + ".");
        }
 
        LoteDao.validarQuantidade(quantidade, lote.getProduto());
        validarMotivoDoLote(motivo, lote);
 
        if (quantidade.compareTo(lote.getSaldoAtual()) > 0) {
            throw new IllegalStateException("Saldo insuficiente no lote " + lote.getId()
                    + ". Disponível: " + lote.getSaldoAtual().toPlainString().replace('.', ',')
                    + " " + lote.getProduto().getUnidadeMedida() + ".");
        }
    }

    // ---------- Apoio ----------

    private void validar(Descarte descarte) {
        if (descarte == null) {
            throw new IllegalArgumentException("Descarte inválido.");
        }
        if (descarte.getDataDescarte() == null) {
            throw new IllegalArgumentException("A data do descarte é obrigatória.");
        }
        // O "== null" vem antes porque List.of não aceita procurar por null
        if (descarte.getMotivo() == null || !MOTIVOS_VALIDOS.contains(descarte.getMotivo())) {
            throw new IllegalArgumentException(
                    "Motivo inválido. Use: " + String.join(" ou ", MOTIVOS_VALIDOS) + ".");
        }
        if (descarte.getItens().isEmpty()) {
            throw new IllegalArgumentException("Adicione pelo menos um item ao descarte.");
        }
        for (ItemDescarte item : descarte.getItens()) {
            if (item == null || item.getLote() == null) {
                throw new IllegalArgumentException("Todo item deve ter um lote.");
            }
        }
    }

    // RN10: lote vencido sai com o motivo "Vencido", que não vale para lote dentro da validade
    private void validarMotivoDoLote(String motivo, Lote lote) {
        if (lote.estaVencido() && !motivo.equals(MOTIVO_VENCIDO)) {
            throw new IllegalArgumentException("O lote " + lote.getId()
                    + " está vencido: use o motivo \"" + MOTIVO_VENCIDO + "\".");
        }
        if (!lote.estaVencido() && motivo.equals(MOTIVO_VENCIDO)) {
            throw new IllegalArgumentException("O lote " + lote.getId() + " ainda não está vencido.");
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
