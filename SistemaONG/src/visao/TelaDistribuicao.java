/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package visao;

import dao.DistribuicaoDao;
import dao.LoteDao;
import dao.ProdutoDao;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import models.Distribuicao;
import models.ItemDistribuicao;
import models.Lote;
import models.Produto;

/**
 *
 * @author davit
 */
public class TelaDistribuicao extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(TelaDistribuicao.class.getName());

    // Acesso aos dados
    private final DistribuicaoDao distribuicaoDao = new DistribuicaoDao();
    private final LoteDao loteDao = new LoteDao();
    private final ProdutoDao produtoDao = new ProdutoDao();

    // Produtos da caixa de seleção, na mesma ordem
    private List<Produto> produtos = new ArrayList<>();

    // Itens da distribuição que está sendo montada, na mesma ordem da tabela de itens
    private final List<ItemDistribuicao> itens = new ArrayList<>();

    // Distribuições exibidas na tabela da aba Listar, na mesma ordem das linhas
    private final List<Distribuicao> distribuicoesListadas = new ArrayList<>();

    /**
     * Creates new form telaDistribuicao
     */
    public TelaDistribuicao() {
        initComponents();
        configurarEventos();
        limparFormulario();
        carregarHistorico();
    }

    // ---------- Eventos ----------

    private void configurarEventos() {
        // Aba Distribuição
        textoCodigoDistribuicao.addActionListener(e -> buscarPorCodigo()); // Enter no campo
        // Sugere o restante do código enquanto o usuário digita
        textoCodigoDistribuicao.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char tecla = e.getKeyChar();
                if (Character.isLetterOrDigit(tecla) || tecla == '-') {
                    // Roda depois que a letra já entrou no campo
                    SwingUtilities.invokeLater(() -> sugerirCodigo());
                }
            }
        });
        comboProdutoDistribuicao.addActionListener(e -> sugerirLote());
        botaoAdicionarItemDistribuicao.addActionListener(e -> adicionarItem());
        botaoRemoverItemDistribuicao.addActionListener(e -> removerItem());
        botaoSalvarDistribuicao.addActionListener(e -> salvar());
        botaoLimparDistribuicao.addActionListener(e -> limparFormulario());
        botaoVoltarCadastroDistribuicao.addActionListener(e -> dispose());

        // Aba Listar
        botaoDetalhesDistribuicao.addActionListener(e -> verDetalhes());
        botaoExcluirDistribuicao.addActionListener(e -> excluir());
        botaoVoltarListagemDistribuicao.addActionListener(e -> dispose());

        // Filtra a tabela enquanto o usuário digita no campo Buscar
        textoBuscarDistribuicao.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                carregarHistorico();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                carregarHistorico();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                carregarHistorico();
            }
        });
    }

    // ---------- Aba Distribuição ----------

    private void carregarProdutos() {
        comboProdutoDistribuicao.removeAllItems();
        try {
            produtos = produtoDao.listar();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
        for (Produto produto : produtos) {
            comboProdutoDistribuicao.addItem(Formatos.produto(produto));
        }
    }

    // Completa o campo com o primeiro código cadastrado que começa com o que foi digitado.
    // A parte sugerida fica marcada: continuar digitando troca, Backspace apaga e Enter aceita
    private void sugerirCodigo() {
        String digitado = textoCodigoDistribuicao.getText();
        String codigo;
        String sugestao = null;
        String interno;
        int posicaoSugerida = -1;
        int posicaoDoNumero = -1;

        if (digitado.isEmpty() || textoCodigoDistribuicao.getCaretPosition() != digitado.length()) {
            return;
        }
        interno = ProdutoDao.codigoInternoPeloNumero(digitado);
        for (int posicao = 0; posicao < produtos.size(); posicao++) {
            codigo = produtos.get(posicao).getCodigo();
            if (codigo.equalsIgnoreCase(digitado)) {
                comboProdutoDistribuicao.setSelectedIndex(posicao);
                return;
            }
            if (codigo.regionMatches(true, 0, digitado, 0, digitado.length())
                    && (sugestao == null || codigo.compareTo(sugestao) < 0)) {
                sugestao = codigo;
                posicaoSugerida = posicao;
            }
            if (codigo.equals(interno)) {
                posicaoDoNumero = posicao;
            }
        }
        if (sugestao != null) {
            textoCodigoDistribuicao.setText(sugestao);
            textoCodigoDistribuicao.setCaretPosition(sugestao.length());
            textoCodigoDistribuicao.moveCaretPosition(digitado.length());
            comboProdutoDistribuicao.setSelectedIndex(posicaoSugerida);
        } else if (posicaoDoNumero >= 0) {
            // Digitou só o número depois do "i": troca pelo código completo
            textoCodigoDistribuicao.setText(interno);
            comboProdutoDistribuicao.setSelectedIndex(posicaoDoNumero);
        }
    }

    // Seleciona na caixa o produto do código informado (RF04)
    private void buscarPorCodigo() {
        String codigo = textoCodigoDistribuicao.getText().trim();

        for (int posicao = 0; posicao < produtos.size(); posicao++) {
            if (produtos.get(posicao).getCodigo().equalsIgnoreCase(codigo)) {
                comboProdutoDistribuicao.setSelectedIndex(posicao);
                textoQuantidadeDistribuicao.requestFocusInWindow();
                return;
            }
        }
        avisar("Nenhum produto cadastrado com esse código.");
    }

    // Mostra o lote que sai a seguir pela regra FEFO, descontando o que já está na tabela
    private void sugerirLote() {
        int posicao = comboProdutoDistribuicao.getSelectedIndex();
        String sugestao = "";
        BigDecimal sobra;

        textoLoteSugerido.setToolTipText(null);
        // Enquanto a caixa é recarregada, ainda não há produto para mostrar
        if (posicao < 0 || posicao >= produtos.size()) {
            textoLoteSugerido.setText("");
            return;
        }

        try {
            sugestao = "Sem saldo disponível";
            for (Lote lote : loteDao.listarDisponiveisPorProduto(produtos.get(posicao).getId())) {
                sobra = lote.getSaldoAtual().subtract(quantidadeDoLote(lote.getId()));
                if (sobra.signum() > 0) {
                    sugestao = "Lote " + lote.getId() + " - " + Formatos.data(lote.getDataValidade());
                    textoLoteSugerido.setToolTipText(sugestao + " | saldo " + Formatos.quantidade(sobra));
                    break;
                }
            }
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
        }
        textoLoteSugerido.setText(sugestao);
    }

    private BigDecimal quantidadeDoLote(int idLote) {
        BigDecimal total = BigDecimal.ZERO;

        for (ItemDistribuicao item : itens) {
            if (item.getLote().getId() == idLote) {
                total = total.add(item.getQuantidade());
            }
        }
        return total;
    }

    private void adicionarItem() {
        int posicao = comboProdutoDistribuicao.getSelectedIndex();
        List<ItemDistribuicao> novos;
        BigDecimal quantidade;
        BigDecimal total;
        int idProduto;

        if (posicao < 0) {
            avisar("Cadastre um produto antes de registrar a distribuição.");
            return;
        }
        idProduto = produtos.get(posicao).getId();

        try {
            quantidade = Formatos.lerQuantidade(textoQuantidadeDistribuicao.getText());
            if (quantidade.signum() == 0) {
                throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
            }

            // Se o produto já está na tabela, soma as quantidades e refaz a divisão entre os lotes
            total = quantidade;
            for (ItemDistribuicao item : itens) {
                if (item.getLote().getProduto().getId() == idProduto) {
                    total = total.add(item.getQuantidade());
                }
            }
            novos = distribuicaoDao.montarItensFefo(idProduto, total);
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }

        itens.removeIf(item -> item.getLote().getProduto().getId() == idProduto);
        itens.addAll(novos);
        mostrarItens();
        sugerirLote();
        textoQuantidadeDistribuicao.setText("");
        textoQuantidadeDistribuicao.requestFocusInWindow();
    }

    // Remove o produto inteiro, para nunca sobrar um lote novo sem o mais antigo (FEFO)
    private void removerItem() {
        int linha = tabelaItensDistribuicao.getSelectedRow();
        int idProduto;
        int resposta;
        long linhasDoProduto;

        if (linha < 0) {
            avisar("Selecione um item na tabela.");
            return;
        }
        idProduto = itens.get(tabelaItensDistribuicao.convertRowIndexToModel(linha))
                .getLote().getProduto().getId();
        linhasDoProduto = itens.stream()
                .filter(item -> item.getLote().getProduto().getId() == idProduto)
                .count();

        if (linhasDoProduto > 1) {
            resposta = JOptionPane.showConfirmDialog(this,
                    "Este produto foi dividido em " + linhasDoProduto + " lotes.\n"
                    + "Todas as linhas dele serão removidas. Deseja continuar?",
                    "Confirmar", JOptionPane.YES_NO_OPTION);
            if (resposta != JOptionPane.YES_OPTION) {
                return;
            }
        }

        itens.removeIf(item -> item.getLote().getProduto().getId() == idProduto);
        mostrarItens();
        sugerirLote();
    }

    private void mostrarItens() {
        DefaultTableModel modelo = (DefaultTableModel) tabelaItensDistribuicao.getModel();

        modelo.setRowCount(0);
        for (ItemDistribuicao item : itens) {
            modelo.addRow(new Object[] {
                item.getLote().getId(),
                item.getLote().getProduto().getNome(),
                Formatos.quantidade(item.getQuantidade()),
                Formatos.data(item.getLote().getDataValidade())
            });
        }
    }

    private void salvar() {
        Distribuicao distribuicao;

        try {
            distribuicao = new Distribuicao(0,
                    Formatos.lerData(textoDataDistribuicao.getText(), "data da distribuição"));
            for (ItemDistribuicao item : itens) {
                distribuicao.adicionarItem(item);
            }
            distribuicaoDao.registrar(distribuicao);
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }

        JOptionPane.showMessageDialog(this,
                "Distribuição " + distribuicao.getId() + " registrada com sucesso!");
        limparFormulario();
        carregarHistorico();
    }

    // Esvazia o formulário e sugere a data de hoje
    private void limparFormulario() {
        textoDataDistribuicao.setText(Formatos.data(LocalDate.now()));
        textoCodigoDistribuicao.setText("");
        textoQuantidadeDistribuicao.setText("");
        itens.clear();
        mostrarItens();
        carregarProdutos();
        sugerirLote();
    }

    // ---------- Aba Listar ----------

    private void carregarHistorico() {
        DefaultTableModel modelo = (DefaultTableModel) tabelaDistribuicoes.getModel();
        String procurado = textoBuscarDistribuicao.getText().trim().toLowerCase();
        List<Distribuicao> distribuicoes;
        boolean achou;

        modelo.setRowCount(0);
        distribuicoesListadas.clear();
        try {
            distribuicoes = distribuicaoDao.listar();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }

        for (Distribuicao distribuicao : distribuicoes) {
            if (procurado.matches("\\d+")) {
                // Só números: é o código da distribuição, que precisa ser igual (a data não entra)
                achou = String.valueOf(distribuicao.getId()).equals(procurado);
            } else if (procurado.contains("/")) {
                achou = Formatos.data(distribuicao.getDataDistribuicao()).contains(procurado);
            } else {
                // Texto: nome do produto (campo vazio mostra tudo)
                achou = procurado.isEmpty();
                for (ItemDistribuicao item : distribuicao.getItens()) {
                    if (item.getLote().getProduto().getNome().toLowerCase().contains(procurado)) {
                        achou = true;
                    }
                }
            }
            // O código do produto só vale inteiro, para um número curto não trazer tudo
            for (ItemDistribuicao item : distribuicao.getItens()) {
                if (item.getLote().getProduto().getCodigo().equalsIgnoreCase(procurado)) {
                    achou = true;
                }
            }
            if (achou) {
                distribuicoesListadas.add(distribuicao);
                modelo.addRow(new Object[] {
                    distribuicao.getId(),
                    Formatos.data(distribuicao.getDataDistribuicao()),
                    distribuicao.getItens().size()
                });
            }
        }
    }

    private void verDetalhes() {
        int linha = tabelaDistribuicoes.getSelectedRow();
        Distribuicao distribuicao;
        String texto;

        if (linha < 0) {
            avisar("Selecione uma distribuição na tabela.");
            return;
        }

        distribuicao = distribuicoesListadas.get(tabelaDistribuicoes.convertRowIndexToModel(linha));
        texto = "Distribuição " + distribuicao.getId() + " - "
                + Formatos.data(distribuicao.getDataDistribuicao()) + "\n";
        for (ItemDistribuicao item : distribuicao.getItens()) {
            texto += "\nLote " + item.getLote().getId() + ": " + item.getLote().getProduto().getNome()
                    + " | quantidade " + Formatos.quantidade(item.getQuantidade())
                    + " | validade " + Formatos.data(item.getLote().getDataValidade());
        }
        JOptionPane.showMessageDialog(this, texto, "Detalhes", JOptionPane.INFORMATION_MESSAGE);
    }

    private void excluir() {
        int linha = tabelaDistribuicoes.getSelectedRow();
        Distribuicao distribuicao;
        int resposta;

        if (linha < 0) {
            avisar("Selecione uma distribuição na tabela.");
            return;
        }
        // Os itens em montagem foram divididos entre os lotes com os saldos de agora
        if (!itens.isEmpty()) {
            avisar("Salve ou limpe a distribuição que está sendo montada antes de excluir outra.");
            return;
        }

        distribuicao = distribuicoesListadas.get(tabelaDistribuicoes.convertRowIndexToModel(linha));
        resposta = JOptionPane.showConfirmDialog(this,
                "Deseja excluir a distribuição " + distribuicao.getId() + "?\n"
                + "As quantidades voltam para o estoque.",
                "Confirmar exclusão", JOptionPane.YES_NO_OPTION);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            distribuicaoDao.excluir(distribuicao.getId());
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
        carregarHistorico();
        sugerirLote();
    }

    // ---------- Mensagens ----------

    private void avisar(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    private void tratarErro(RuntimeException e) {
        if (e instanceof UncheckedIOException) {
            JOptionPane.showMessageDialog(this,
                    "Não foi possível acessar os arquivos de dados.\n" + e.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        } else {
            avisar(e.getMessage());
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        abasDistribuicao = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        textoDataDistribuicao = new javax.swing.JFormattedTextField();
        jLabel7 = new javax.swing.JLabel();
        textoCodigoDistribuicao = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        comboProdutoDistribuicao = new javax.swing.JComboBox<>();
        jLabel4 = new javax.swing.JLabel();
        textoQuantidadeDistribuicao = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        textoLoteSugerido = new javax.swing.JTextField();
        botaoAdicionarItemDistribuicao = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        tabelaItensDistribuicao = new javax.swing.JTable();
        botaoRemoverItemDistribuicao = new javax.swing.JButton();
        botaoSalvarDistribuicao = new javax.swing.JButton();
        botaoLimparDistribuicao = new javax.swing.JButton();
        botaoVoltarCadastroDistribuicao = new javax.swing.JButton();
        jPanel2 = new javax.swing.JPanel();
        jLabel6 = new javax.swing.JLabel();
        textoBuscarDistribuicao = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        tabelaDistribuicoes = new javax.swing.JTable();
        botaoDetalhesDistribuicao = new javax.swing.JButton();
        botaoExcluirDistribuicao = new javax.swing.JButton();
        botaoVoltarListagemDistribuicao = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel2.setText("Data:");

        try {
            textoDataDistribuicao.setFormatterFactory(new javax.swing.text.DefaultFormatterFactory(new javax.swing.text.MaskFormatter("##/##/####")));
        } catch (java.text.ParseException ex) {
            ex.printStackTrace();
        }

        jLabel7.setText("Código:");

        jLabel3.setText("Produto:");

        comboProdutoDistribuicao.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        jLabel4.setText("Quantidade:");

        textoQuantidadeDistribuicao.setBackground(new java.awt.Color(204, 204, 204));

        jLabel5.setText("Lote (FEFO):");

        textoLoteSugerido.setBackground(new java.awt.Color(204, 204, 204));
        textoLoteSugerido.setEditable(false);

        botaoAdicionarItemDistribuicao.setText("Adicionar Item");

        tabelaItensDistribuicao.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Lote", "Produto", "Quantidade", "Validade"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tabelaItensDistribuicao.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane2.setViewportView(tabelaItensDistribuicao);

        botaoRemoverItemDistribuicao.setText("Remover Item");

        botaoSalvarDistribuicao.setText("Salvar Distribuição");

        botaoLimparDistribuicao.setText("Limpar");

        botaoVoltarCadastroDistribuicao.setText("Voltar");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(18, 18, 18)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel2)
                                    .addComponent(jLabel7)
                                    .addComponent(jLabel3)
                                    .addComponent(jLabel4)
                                    .addComponent(jLabel5))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(textoDataDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(textoCodigoDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(comboProdutoDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, 340, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(textoQuantidadeDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(textoLoteSugerido, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(botaoAdicionarItemDistribuicao)))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(botaoRemoverItemDistribuicao))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(botaoSalvarDistribuicao)
                        .addGap(18, 18, 18)
                        .addComponent(botaoLimparDistribuicao)
                        .addGap(18, 18, 18)
                        .addComponent(botaoVoltarCadastroDistribuicao)))
                .addContainerGap(107, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(textoDataDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel7)
                    .addComponent(textoCodigoDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(comboProdutoDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(textoQuantidadeDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(textoLoteSugerido, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(botaoAdicionarItemDistribuicao)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 149, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(botaoRemoverItemDistribuicao)
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoSalvarDistribuicao)
                    .addComponent(botaoLimparDistribuicao)
                    .addComponent(botaoVoltarCadastroDistribuicao))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        abasDistribuicao.addTab("Distribuição", jPanel1);

        jLabel6.setText("Buscar:");

        textoBuscarDistribuicao.setBackground(new java.awt.Color(204, 204, 204));

        tabelaDistribuicoes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null},
                {null, null, null},
                {null, null, null},
                {null, null, null}
            },
            new String [] {
                "Código", "Data", "Total de Itens"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tabelaDistribuicoes.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane1.setViewportView(tabelaDistribuicoes);

        botaoDetalhesDistribuicao.setText("Ver detalhes");

        botaoExcluirDistribuicao.setText("Excluir");

        botaoVoltarListagemDistribuicao.setText("Voltar");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(77, 77, 77)
                .addComponent(jLabel6)
                .addGap(18, 18, 18)
                .addComponent(textoBuscarDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(35, 35, 35)
                .addComponent(botaoDetalhesDistribuicao)
                .addGap(18, 18, 18)
                .addComponent(botaoExcluirDistribuicao)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 40, Short.MAX_VALUE)
                .addComponent(botaoVoltarListagemDistribuicao)
                .addGap(86, 86, 86))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel6)
                    .addComponent(textoBuscarDistribuicao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 176, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoDetalhesDistribuicao)
                    .addComponent(botaoExcluirDistribuicao)
                    .addComponent(botaoVoltarListagemDistribuicao))
                .addContainerGap(226, Short.MAX_VALUE))
        );

        abasDistribuicao.addTab("Listar", jPanel2);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasDistribuicao)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasDistribuicao)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new TelaDistribuicao().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTabbedPane abasDistribuicao;
    private javax.swing.JButton botaoAdicionarItemDistribuicao;
    private javax.swing.JButton botaoDetalhesDistribuicao;
    private javax.swing.JButton botaoExcluirDistribuicao;
    private javax.swing.JButton botaoLimparDistribuicao;
    private javax.swing.JButton botaoRemoverItemDistribuicao;
    private javax.swing.JButton botaoSalvarDistribuicao;
    private javax.swing.JButton botaoVoltarCadastroDistribuicao;
    private javax.swing.JButton botaoVoltarListagemDistribuicao;
    private javax.swing.JComboBox<String> comboProdutoDistribuicao;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable tabelaDistribuicoes;
    private javax.swing.JTable tabelaItensDistribuicao;
    private javax.swing.JTextField textoBuscarDistribuicao;
    private javax.swing.JTextField textoCodigoDistribuicao;
    private javax.swing.JFormattedTextField textoDataDistribuicao;
    private javax.swing.JTextField textoLoteSugerido;
    private javax.swing.JTextField textoQuantidadeDistribuicao;
    // End of variables declaration//GEN-END:variables
}
