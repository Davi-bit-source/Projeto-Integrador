/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package visao;

import dao.DoacaoDao;
import dao.ProdutoDao;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import models.Doacao;
import models.Lote;
import models.Produto;

/**
 *
 * @author davit
 */
public class TelaDoacao extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(TelaDoacao.class.getName());

    // Acesso aos dados
    private final DoacaoDao doacaoDao = new DoacaoDao();
    private final ProdutoDao produtoDao = new ProdutoDao();

    // Produtos da caixa de seleção, na mesma ordem
    private List<Produto> produtos = new ArrayList<>();

    // Lotes da doação que está sendo montada, na mesma ordem da tabela de itens
    private final List<Lote> itens = new ArrayList<>();

    // Doações exibidas na tabela da aba Listar, na mesma ordem das linhas
    private final List<Doacao> doacoesListadas = new ArrayList<>();

    /**
     * Creates new form telaDoacao
     */
    public TelaDoacao() {
        initComponents();
        configurarEventos();
        limparFormulario();
        carregarHistorico();
    }

    // ---------- Eventos ----------

    private void configurarEventos() {
        // Tabelas sem edição e com uma linha selecionada por vez
        tabelaDoacoes.setDefaultEditor(Object.class, null);
        tabelaDoacoes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelaItensDoacao.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Aba Doação
        textoCodigoDoacao.addActionListener(e -> buscarPorCodigo()); // Enter no campo
        // Sugere o restante do código enquanto o usuário digita
        textoCodigoDoacao.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char tecla = e.getKeyChar();
                if (Character.isLetterOrDigit(tecla) || tecla == '-') {
                    // Roda depois que a letra já entrou no campo
                    SwingUtilities.invokeLater(() -> sugerirCodigo());
                }
            }
        });
        botaoAdicionarItemDoacao.addActionListener(e -> adicionarItem());
        botaoRemoverItemDoacao.addActionListener(e -> removerItem());
        botaoSalvarDoacao.addActionListener(e -> salvar());
        botaoLimparDoacao.addActionListener(e -> limparFormulario());
        botaoVoltarCadastroDoacao.addActionListener(e -> dispose());

        // Aba Listar
        botaoDetalhesDoacao.addActionListener(e -> verDetalhes());
        botaoVoltarListagemDoacao.addActionListener(e -> dispose());

        // Filtra a tabela enquanto o usuário digita no campo Buscar
        textoBuscarDoacao.getDocument().addDocumentListener(new DocumentListener() {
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

    // ---------- Aba Doação ----------

    private void carregarProdutos() {
        comboProdutoDoacao.removeAllItems();
        try {
            produtos = produtoDao.listar();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
        for (Produto produto : produtos) {
            comboProdutoDoacao.addItem(Formatos.produto(produto));
        }
    }

    // Completa o campo com o primeiro código cadastrado que começa com o que foi digitado.
    // A parte sugerida fica marcada: continuar digitando troca, Backspace apaga e Enter aceita
    private void sugerirCodigo() {
        String digitado = textoCodigoDoacao.getText();
        String codigo;
        String sugestao = null;
        String interno;
        int posicaoSugerida = -1;
        int posicaoDoNumero = -1;

        if (digitado.isEmpty() || textoCodigoDoacao.getCaretPosition() != digitado.length()) {
            return;
        }
        interno = ProdutoDao.codigoInternoPeloNumero(digitado);
        for (int posicao = 0; posicao < produtos.size(); posicao++) {
            codigo = produtos.get(posicao).getCodigo();
            if (codigo.equalsIgnoreCase(digitado)) {
                comboProdutoDoacao.setSelectedIndex(posicao);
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
            textoCodigoDoacao.setText(sugestao);
            textoCodigoDoacao.setCaretPosition(sugestao.length());
            textoCodigoDoacao.moveCaretPosition(digitado.length());
            comboProdutoDoacao.setSelectedIndex(posicaoSugerida);
        } else if (posicaoDoNumero >= 0) {
            // Digitou só o número depois do "i": troca pelo código completo
            textoCodigoDoacao.setText(interno);
            comboProdutoDoacao.setSelectedIndex(posicaoDoNumero);
        }
    }

    // Seleciona na caixa o produto do código informado (RF04)
    private void buscarPorCodigo() {
        String codigo = textoCodigoDoacao.getText().trim();

        for (int posicao = 0; posicao < produtos.size(); posicao++) {
            if (produtos.get(posicao).getCodigo().equalsIgnoreCase(codigo)) {
                comboProdutoDoacao.setSelectedIndex(posicao);
                textoQuantidadeDoacao.requestFocusInWindow();
                return;
            }
        }
        avisar("Nenhum produto cadastrado com esse código.");
    }

    private void adicionarItem() {
        int posicao = comboProdutoDoacao.getSelectedIndex();
        Lote lote;

        if (posicao < 0) {
            avisar("Cadastre um produto antes de registrar a doação.");
            return;
        }

        try {
            lote = new Lote(0,
                    Formatos.lerData(textoValidadeDoacao.getText(), "data de validade"),
                    Formatos.lerQuantidade(textoQuantidadeDoacao.getText()),
                    produtos.get(posicao));
            doacaoDao.validarItem(lote);
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }

        itens.add(lote);
        mostrarItens();
        textoQuantidadeDoacao.setText("");
        textoValidadeDoacao.setText("");
        textoQuantidadeDoacao.requestFocusInWindow();
    }

    private void removerItem() {
        int linha = tabelaItensDoacao.getSelectedRow();

        if (linha < 0) {
            avisar("Selecione um item na tabela.");
            return;
        }
        itens.remove(tabelaItensDoacao.convertRowIndexToModel(linha));
        mostrarItens();
    }

    private void mostrarItens() {
        DefaultTableModel modelo = (DefaultTableModel) tabelaItensDoacao.getModel();

        modelo.setRowCount(0);
        for (Lote lote : itens) {
            modelo.addRow(new Object[] {
                lote.getProduto().getNome(),
                Formatos.quantidade(lote.getQuantidadeInicial()),
                Formatos.data(lote.getDataValidade())
            });
        }
    }

    private void salvar() {
        Doacao doacao;

        try {
            doacao = new Doacao(0, Formatos.lerData(textoDataDoacao.getText(), "data da doação"));
            for (Lote lote : itens) {
                doacao.adicionarLote(lote);
            }
            doacaoDao.registrar(doacao);
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }

        JOptionPane.showMessageDialog(this, "Doação " + doacao.getId() + " registrada com sucesso!");
        limparFormulario();
        carregarHistorico();
    }

    // Esvazia o formulário e sugere a data de hoje
    private void limparFormulario() {
        textoDataDoacao.setText(Formatos.data(LocalDate.now()));
        textoCodigoDoacao.setText("");
        textoQuantidadeDoacao.setText("");
        textoValidadeDoacao.setText("");
        itens.clear();
        mostrarItens();
        carregarProdutos();
    }

    // ---------- Aba Listar ----------

    private void carregarHistorico() {
        DefaultTableModel modelo = (DefaultTableModel) tabelaDoacoes.getModel();
        String procurado = textoBuscarDoacao.getText().trim().toLowerCase();
        List<Doacao> doacoes;
        boolean achou;

        modelo.setRowCount(0);
        doacoesListadas.clear();
        try {
            doacoes = doacaoDao.listar();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }

        for (Doacao doacao : doacoes) {
            if (procurado.matches("\\d+")) {
                // Só números: é o código da doação, que precisa ser igual (a data não entra)
                achou = String.valueOf(doacao.getId()).equals(procurado);
            } else if (procurado.contains("/")) {
                achou = Formatos.data(doacao.getDataRecebimento()).contains(procurado);
            } else {
                // Texto: nome do produto (campo vazio mostra tudo)
                achou = procurado.isEmpty();
                for (Lote lote : doacao.getLotes()) {
                    if (lote.getProduto().getNome().toLowerCase().contains(procurado)) {
                        achou = true;
                    }
                }
            }
            // O código do produto só vale inteiro, para um número curto não trazer tudo
            for (Lote lote : doacao.getLotes()) {
                if (lote.getProduto().getCodigo().equalsIgnoreCase(procurado)) {
                    achou = true;
                }
            }
            if (achou) {
                doacoesListadas.add(doacao);
                modelo.addRow(new Object[] {
                    doacao.getId(),
                    Formatos.data(doacao.getDataRecebimento()),
                    doacao.getLotes().size()
                });
            }
        }
    }

    private void verDetalhes() {
        int linha = tabelaDoacoes.getSelectedRow();
        Doacao doacao;
        String texto;

        if (linha < 0) {
            avisar("Selecione uma doação na tabela.");
            return;
        }

        doacao = doacoesListadas.get(tabelaDoacoes.convertRowIndexToModel(linha));
        texto = "Doação " + doacao.getId() + " - " + Formatos.data(doacao.getDataRecebimento()) + "\n";
        for (Lote lote : doacao.getLotes()) {
            texto += "\nLote " + lote.getId() + ": " + lote.getProduto().getNome()
                    + " | quantidade " + Formatos.quantidade(lote.getQuantidadeInicial())
                    + " | validade " + Formatos.data(lote.getDataValidade())
                    + " | saldo " + Formatos.quantidade(lote.getSaldoAtual());
        }
        JOptionPane.showMessageDialog(this, texto, "Detalhes", JOptionPane.INFORMATION_MESSAGE);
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

        abasDoacao = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        textoDataDoacao = new javax.swing.JFormattedTextField();
        jLabel7 = new javax.swing.JLabel();
        textoCodigoDoacao = new javax.swing.JTextField();
        jLabel3 = new javax.swing.JLabel();
        comboProdutoDoacao = new javax.swing.JComboBox<>();
        jLabel4 = new javax.swing.JLabel();
        textoQuantidadeDoacao = new javax.swing.JTextField();
        jLabel5 = new javax.swing.JLabel();
        textoValidadeDoacao = new javax.swing.JFormattedTextField();
        botaoAdicionarItemDoacao = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        tabelaItensDoacao = new javax.swing.JTable();
        botaoRemoverItemDoacao = new javax.swing.JButton();
        botaoSalvarDoacao = new javax.swing.JButton();
        botaoLimparDoacao = new javax.swing.JButton();
        botaoVoltarCadastroDoacao = new javax.swing.JButton();
        jPanel2 = new javax.swing.JPanel();
        jLabel6 = new javax.swing.JLabel();
        textoBuscarDoacao = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        tabelaDoacoes = new javax.swing.JTable();
        botaoDetalhesDoacao = new javax.swing.JButton();
        botaoVoltarListagemDoacao = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel2.setText("Data:");

        try {
            textoDataDoacao.setFormatterFactory(new javax.swing.text.DefaultFormatterFactory(new javax.swing.text.MaskFormatter("##/##/####")));
        } catch (java.text.ParseException ex) {
            ex.printStackTrace();
        }

        jLabel7.setText("Código:");

        jLabel3.setText("Produto:");

        comboProdutoDoacao.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        jLabel4.setText("Quantidade:");

        textoQuantidadeDoacao.setBackground(new java.awt.Color(204, 204, 204));

        jLabel5.setText("Validade:");

        try {
            textoValidadeDoacao.setFormatterFactory(new javax.swing.text.DefaultFormatterFactory(new javax.swing.text.MaskFormatter("##/##/####")));
        } catch (java.text.ParseException ex) {
            ex.printStackTrace();
        }

        botaoAdicionarItemDoacao.setText("Adicionar Item");

        tabelaItensDoacao.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null},
                {null, null, null},
                {null, null, null},
                {null, null, null}
            },
            new String [] {
                "Produto", "Quantidade", "Validade"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane2.setViewportView(tabelaItensDoacao);

        botaoRemoverItemDoacao.setText("Remover Item");

        botaoSalvarDoacao.setText("Salvar Doação");

        botaoLimparDoacao.setText("Limpar");

        botaoVoltarCadastroDoacao.setText("Voltar");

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
                            .addComponent(botaoAdicionarItemDoacao)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(textoDataDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, 97, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 53, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(textoCodigoDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 53, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(comboProdutoDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, 340, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel4)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(textoQuantidadeDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jLabel5)
                                .addGap(18, 18, 18)
                                .addComponent(textoValidadeDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(botaoRemoverItemDoacao))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(botaoSalvarDoacao)
                        .addGap(18, 18, 18)
                        .addComponent(botaoLimparDoacao)
                        .addGap(18, 18, 18)
                        .addComponent(botaoVoltarCadastroDoacao)))
                .addContainerGap(107, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(textoDataDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel7)
                    .addComponent(textoCodigoDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(comboProdutoDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(textoQuantidadeDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(textoValidadeDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(botaoAdicionarItemDoacao)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 149, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(botaoRemoverItemDoacao)
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoSalvarDoacao)
                    .addComponent(botaoLimparDoacao)
                    .addComponent(botaoVoltarCadastroDoacao))
                .addContainerGap(9, Short.MAX_VALUE))
        );

        abasDoacao.addTab("Doação\n", jPanel1);

        jLabel6.setText("Buscar:");

        textoBuscarDoacao.setBackground(new java.awt.Color(204, 204, 204));

        tabelaDoacoes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null},
                {null, null, null},
                {null, null, null},
                {null, null, null}
            },
            new String [] {
                "Código", "Data", "Total de Itens"
            }
        ));
        jScrollPane1.setViewportView(tabelaDoacoes);

        botaoDetalhesDoacao.setText("Ver detalhes");

        botaoVoltarListagemDoacao.setText("Voltar");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(77, 77, 77)
                .addComponent(jLabel6)
                .addGap(18, 18, 18)
                .addComponent(textoBuscarDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(35, 35, 35)
                .addComponent(botaoDetalhesDoacao)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 111, Short.MAX_VALUE)
                .addComponent(botaoVoltarListagemDoacao)
                .addGap(86, 86, 86))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel6)
                    .addComponent(textoBuscarDoacao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 176, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoDetalhesDoacao)
                    .addComponent(botaoVoltarListagemDoacao))
                .addContainerGap(226, Short.MAX_VALUE))
        );

        abasDoacao.addTab("Listar ", jPanel2);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasDoacao)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasDoacao)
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
        java.awt.EventQueue.invokeLater(() -> new TelaDoacao().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTabbedPane abasDoacao;
    private javax.swing.JButton botaoAdicionarItemDoacao;
    private javax.swing.JButton botaoDetalhesDoacao;
    private javax.swing.JButton botaoLimparDoacao;
    private javax.swing.JButton botaoRemoverItemDoacao;
    private javax.swing.JButton botaoSalvarDoacao;
    private javax.swing.JButton botaoVoltarCadastroDoacao;
    private javax.swing.JButton botaoVoltarListagemDoacao;
    private javax.swing.JComboBox<String> comboProdutoDoacao;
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
    private javax.swing.JTable tabelaDoacoes;
    private javax.swing.JTable tabelaItensDoacao;
    private javax.swing.JTextField textoBuscarDoacao;
    private javax.swing.JTextField textoCodigoDoacao;
    private javax.swing.JFormattedTextField textoDataDoacao;
    private javax.swing.JTextField textoQuantidadeDoacao;
    private javax.swing.JFormattedTextField textoValidadeDoacao;
    // End of variables declaration//GEN-END:variables
}
