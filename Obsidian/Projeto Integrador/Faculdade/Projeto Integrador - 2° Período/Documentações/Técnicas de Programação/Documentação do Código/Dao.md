

# Dao


## ArquivoCsv

```java
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import java.util.List;
import java.util.Map;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;


/**
 *
 * @author davit
 */
public final class ArquivoCsv {
    
    // Nomes dos arquivos
    
    public static final String PRODUTOS = "produtos.csv";
    public static final String DOACOES = "doacoes.csv";
    public static final String LOTES = "lotes.csv";
    public static final String DISTRIBUICOES = "distribuicoes.csv";
    public static final String ITENS_DISTRIBUICAO = "itens_distribuicao.csv";
    public static final String DESCARTES = "descartes.csv";
    public static final String ITENS_DESCARTE = "itens_descarte.csv";
    // Códigos internos já usados, para nunca repetir um deles (RN04)
    public static final String CODIGOS_INTERNOS = "codigos_internos.csv";
    
    // Carga inicial de produtos (única que vai para o repositório)
    public static final String PRODUTOS_SEED = "produtos_seed.csv";

    public static final String SEPARADOR = ";";

    // Relativa à pasta onde o programa é executado (a raiz do projeto, SistemaONG)
    private static final Path PASTA = Paths.get("data");

    // Cabeçalho de cada arquivo (define também o número de colunas esperado)
    private static final Map<String, String> CABECALHOS = new LinkedHashMap<>();

    static {
        CABECALHOS.put(PRODUTOS, "id;codigo;nome;conteudo;marca;unidadeMedida");
        CABECALHOS.put(DOACOES, "id;dataRecebimento");
        CABECALHOS.put(LOTES, "id;idProduto;idDoacao;dataValidade;quantidadeInicial;saldoAtual");
        CABECALHOS.put(DISTRIBUICOES, "id;dataDistribuicao");
        CABECALHOS.put(ITENS_DISTRIBUICAO, "id;idDistribuicao;idLote;quantidade");
        CABECALHOS.put(DESCARTES, "id;dataDescarte;motivo");
        CABECALHOS.put(ITENS_DESCARTE, "id;idDescarte;idLote;quantidade");
        CABECALHOS.put(CODIGOS_INTERNOS, "numero");
    }

    private ArquivoCsv() {
        // Classe utilitária: não deve ser instanciada
    }

    /**
     * Garante que a pasta "data" e todos os arquivos existam.
     * - Se produtos.csv não existir, ele é criado a partir do produtos_seed.csv.
     * - Os demais arquivos que não existirem são criados só com o cabeçalho.
     * Arquivos que já existem nunca são alterados.
     */
    public static void inicializar() {
        try {
            Files.createDirectories(PASTA);

            for (Map.Entry<String, String> entrada : CABECALHOS.entrySet()) {
                Path arquivo = PASTA.resolve(entrada.getKey());
                if (Files.exists(arquivo)) {
                    continue;
                }

                Path seed = PASTA.resolve(PRODUTOS_SEED);
                if (entrada.getKey().equals(PRODUTOS) && Files.exists(seed)) {
                    Files.copy(seed, arquivo);
                } else {
                    Files.write(arquivo, List.of(entrada.getValue()), StandardCharsets.UTF_8);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível preparar a pasta de dados.", e);
        }
    }

    /**
     * Lê um arquivo e devolve uma lista com um vetor de campos por linha de dados.
     * O cabeçalho e as linhas em branco são ignorados. Campos vazios viram "".
     */
    public static List<String[]> ler(String nomeArquivo) {
        inicializar();
        int colunas = colunasEsperadas(nomeArquivo);

        List<String> linhas;
        try {
            linhas = Files.readAllLines(PASTA.resolve(nomeArquivo), StandardCharsets.UTF_8);
        } catch (MalformedInputException e) {
            throw new UncheckedIOException("O arquivo " + nomeArquivo
                    + " não está em UTF-8. Reabra e salve com a codificação UTF-8.", e);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler o arquivo " + nomeArquivo + ".", e);
        }

        List<String[]> registros = new ArrayList<>();

        // Começa em 1 para pular o cabeçalho
        for (int i = 1; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.isBlank()) {
                continue;
            }

            // O -1 mantém os campos vazios do final da linha
            String[] campos = linha.split(SEPARADOR, -1);
            if (campos.length != colunas) {
                throw new IllegalStateException("Linha " + (i + 1) + " de " + nomeArquivo
                        + " tem " + campos.length + " colunas, mas eram esperadas " + colunas + ".");
            }
            registros.add(campos);
        }
        return registros;
    }

    /**
     * Reescreve o arquivo inteiro com o cabeçalho e os registros recebidos.
     * Primeiro grava um arquivo temporário e só depois troca pelo original, assim
     * um erro no meio da gravação não deixa o arquivo pela metade.
     */
    public static void gravar(String nomeArquivo, List<String[]> registros) {
        inicializar();
        int colunas = colunasEsperadas(nomeArquivo);

        List<String> linhas = new ArrayList<>();
        linhas.add(CABECALHOS.get(nomeArquivo));

        for (String[] campos : registros) {
            if (campos.length != colunas) {
                throw new IllegalArgumentException("O registro tem " + campos.length
                        + " campos, mas " + nomeArquivo + " exige " + colunas + ".");
            }

            String[] limpos = new String[campos.length];
            for (int i = 0; i < campos.length; i++) {
                limpos[i] = campos[i] == null ? "" : campos[i];
                validarCampo(limpos[i]);
            }
            linhas.add(String.join(SEPARADOR, limpos));
        }

        Path arquivo = PASTA.resolve(nomeArquivo);
        Path temporario = PASTA.resolve(nomeArquivo + ".tmp");
        try {
            Files.write(temporario, linhas, StandardCharsets.UTF_8);
            Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível gravar o arquivo " + nomeArquivo + ".", e);
        }
    }

    /**
     * Rejeita valores que quebrariam o formato do arquivo: o separador ";" e
     * quebras de linha. Deve ser chamado também antes de cadastrar pela tela.
     */
    public static void validarCampo(String valor) {
        if (valor != null && (valor.contains(SEPARADOR) || valor.contains("\n") || valor.contains("\r"))) {
            throw new IllegalArgumentException("O texto não pode conter ponto e vírgula (;) nem quebra de linha.");
        }
    }

    /**
     * Próximo id livre: o maior id da primeira coluna + 1 (ou 1, se não houver registros).
     */
    public static int proximoId(List<String[]> registros) {
        int maior = 0;
        for (String[] campos : registros) {
            maior = Math.max(maior, Integer.parseInt(campos[0]));
        }
        return maior + 1;
    }

    private static int colunasEsperadas(String nomeArquivo) {
        String cabecalho = CABECALHOS.get(nomeArquivo);
        if (cabecalho == null) {
            throw new IllegalArgumentException("Arquivo CSV desconhecido: " + nomeArquivo);
        }
        return cabecalho.split(SEPARADOR).length;
    }
    
}

```


## DescarteDao

```java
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

```


## DistribuiçãoDao


```java
package dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.Distribuicao;
import models.ItemDistribuicao;
import models.Lote;
import models.Produto;
import models.RelatorioPeriodo;
import models.ResumoProduto;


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
    
    
    // ---------- Relatórios ----------
    
    
    /**
     * Relatório de distribuição (RF14): as distribuições feitas entre as duas
     * datas, inclusive (RN12), com a quantidade total distribuída de cada produto.
     */
    
    
    public RelatorioPeriodo gerarRelatorio(LocalDate dataInicio, LocalDate dataFim) {
        RelatorioPeriodo relatorio = new RelatorioPeriodo(dataInicio, dataFim);
        Map<Integer, ResumoProduto> resumos = new LinkedHashMap<>();
        int idProduto;

        for (Distribuicao distribuicao : listar()) {
            if (!relatorio.contem(distribuicao.getDataDistribuicao())) {
                continue;
            }
            relatorio.contarRegistro();

            for (ItemDistribuicao item : distribuicao.getItens()) {
                idProduto = item.getLote().getProduto().getId();
                resumos.computeIfAbsent(idProduto, id -> new ResumoProduto(item.getLote().getProduto()))
                        .somar(item.getQuantidade());
            }
        }

        relatorio.definirLinhas(resumos.values());
        return relatorio;
    }
    
    
    /**
     * Quantidades de um produto em cada distribuição do período, uma por
     * distribuição (RF16). Os itens do mesmo produto na mesma distribuição, que
     * podem vir de lotes diferentes pelo FEFO, são somados.
     */
    
    public List<BigDecimal> listarQuantidadesPorDistribuicao(int idProduto,
            LocalDate dataInicio, LocalDate dataFim) {
        RelatorioPeriodo periodo = new RelatorioPeriodo(dataInicio, dataFim);
        List<BigDecimal> quantidades = new ArrayList<>();
        BigDecimal total;
        boolean achou;

        for (Distribuicao distribuicao : listar()) {
            if (!periodo.contem(distribuicao.getDataDistribuicao())) {
                continue;
            }
            total = BigDecimal.ZERO;
            achou = false;

            for (ItemDistribuicao item : distribuicao.getItens()) {
                if (item.getLote().getProduto().getId() == idProduto) {
                    total = total.add(item.getQuantidade());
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

    /**
     * Exclui uma distribuição registrada por engano: devolve as quantidades aos
     * lotes e apaga a distribuição e os itens dela.
     */
    public void excluir(int id) {
        Distribuicao distribuicao = buscarPorId(id);
        ProdutoDao produtoDao = new ProdutoDao();
        List<Lote> todosLotes;
        Map<Integer, Lote> lotes;
        List<String[]> distribuicoes;
        List<String[]> itens;
        Lote lote;

        if (distribuicao == null) {
            throw new IllegalArgumentException("Distribuição não encontrada.");
        }

        todosLotes = loteDao.listar();
        lotes = lotesPorId(todosLotes);
        for (ItemDistribuicao item : distribuicao.getItens()) {
            lote = lotes.get(item.getLote().getId());
            // Um produto que já foi excluído não pode voltar a ter saldo
            if (produtoDao.buscarPorId(lote.getProduto().getId()) == null) {
                throw new IllegalStateException(
                        "Um produto desta distribuição já foi excluído, por isso ela não pode ser excluída.");
            }
            lote.setSaldoAtual(lote.getSaldoAtual().add(item.getQuantidade()));
        }

        distribuicoes = ArquivoCsv.ler(ArquivoCsv.DISTRIBUICOES);
        itens = ArquivoCsv.ler(ArquivoCsv.ITENS_DISTRIBUICAO);
        distribuicoes.removeIf(campos -> Integer.parseInt(campos[0]) == id);
        itens.removeIf(campos -> Integer.parseInt(campos[1]) == id);

        ArquivoCsv.gravar(ArquivoCsv.DISTRIBUICOES, distribuicoes);
        ArquivoCsv.gravar(ArquivoCsv.ITENS_DISTRIBUICAO, itens);
        loteDao.gravar(todosLotes);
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

```


## DoacaoDao


```java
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

```


## LoteDao


```java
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

```


## ProdutoDao


```java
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

```


















































