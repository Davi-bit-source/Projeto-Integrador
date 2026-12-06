/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package visao;

import dao.DescarteDao;
import dao.LoteDao;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import models.Descarte;
import models.ItemDescarte;
import models.Lote; 

/**
 *
 * @author davit
 */
public class TelaDescarte extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(TelaDescarte.class.getName());

     // Acesso aos dados
    private final DescarteDao descarteDao = new DescarteDao();
    private final LoteDao loteDao = new LoteDao();
 
    // Lotes da caixa de seleção, na mesma ordem
    private List<Lote> lotes = new ArrayList<>();
 
    // Itens do descarte que está sendo montado, na mesma ordem da tabela de itens
    private final List<ItemDescarte> itens = new ArrayList<>();
 
    // Descartes exibidos na tabela da aba Listar, na mesma ordem das linhas
    private final List<Descarte> descartesListados = new ArrayList<>();
 
    // Motivo em uso. A caixa de lotes depende dele: vencidos para "Vencido", os demais para "Impróprio..."
    private String motivoAtual;
    private boolean ignorarTrocaDeMotivo = false;
 
    /**
     * Creates new form telaDescarte
     */
    public TelaDescarte() {
        initComponents();
        configurarEventos();
        limparFormulario();
        carregarHistorico();
    }
 
    // ---------- Eventos ----------
 
    private void configurarEventos() {
        // Tabelas sem edição e com uma linha selecionada por vez
        tabelaItensDescarte.setDefaultEditor(Object.class, null);
        tabelaItensDescarte.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelaDescartes.setDefaultEditor(Object.class, null);
        tabelaDescartes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
 
        // Aba Descarte
        comboMotivoDescarte.addActionListener(e -> trocarMotivo());
        botaoAdicionarItemDescarte.addActionListener(e -> adicionarItem());
        botaoRemoverItemDescarte.addActionListener(e -> removerItem());
        botaoSalvarDescarte.addActionListener(e -> salvar());
        botaoLimparDescarte.addActionListener(e -> limparFormulario());
        botaoVoltarCadastroDescarte.addActionListener(e -> dispose());
 
        // Aba Listar
        botaoDetalhesDescarte.addActionListener(e -> verDetalhes());
        botaoVoltarListagemDescarte.addActionListener(e -> dispose());
 
        botaoBuscarDescarte.addActionListener(e -> carregarHistorico());
        textoBuscarDescarte.addActionListener(e -> carregarHistorico());

        // Filtra a tabela enquanto o usuário digita no campo Buscar
        textoBuscarDescarte.getDocument().addDocumentListener(new DocumentListener() {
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
 
    // ---------- Aba Descarte ----------
 
    // Trocar o motivo muda os lotes possíveis, então os itens já adicionados deixam de valer (RN10)
    private void trocarMotivo() {
        String novo = (String) comboMotivoDescarte.getSelectedItem();
 
        if (ignorarTrocaDeMotivo || novo == null || novo.equals(motivoAtual)) {
            return;
        }
 
        if (!itens.isEmpty()) {
            int resposta = JOptionPane.showConfirmDialog(this,
                    "Trocar o motivo remove os itens já adicionados.\nDeseja continuar?",
                    "Confirmar", JOptionPane.YES_NO_OPTION);
            if (resposta != JOptionPane.YES_OPTION) {
                ignorarTrocaDeMotivo = true;
                comboMotivoDescarte.setSelectedItem(motivoAtual);
                ignorarTrocaDeMotivo = false;
                return;
            }
            itens.clear();
            mostrarItens();
        }
 
        motivoAtual = novo;
        carregarLotes();
    }
 
    // Lotes que podem ser descartados com o motivo escolhido, descontando o que já está na tabela
    private void carregarLotes() {
        List<Lote> candidatos = new ArrayList<>();
        BigDecimal sobra;
 
        comboLoteDescarte.removeAllItems();
        lotes = new ArrayList<>();
 
        try {
            if (DescarteDao.MOTIVO_VENCIDO.equals(motivoAtual)) {
                candidatos = loteDao.listarVencidos();
            } else {
                for (Lote lote : loteDao.listarComSaldo()) {
                    if (!lote.estaVencido()) {
                        candidatos.add(lote);
                    }
                }
            }
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
 
        for (Lote lote : candidatos) {
            sobra = lote.getSaldoAtual().subtract(quantidadeDoLote(lote.getId()));
            if (sobra.signum() > 0) {
                lotes.add(lote);
                comboLoteDescarte.addItem("Lote " + lote.getId() + " - " + Formatos.produto(lote.getProduto())
                        + " | validade " + Formatos.data(lote.getDataValidade())
                        + " | saldo " + Formatos.quantidade(sobra));
            }
        }
    }
 
    private BigDecimal quantidadeDoLote(int idLote) {
        BigDecimal total = BigDecimal.ZERO;
 
        for (ItemDescarte item : itens) {
            if (item.getLote().getId() == idLote) {
                total = total.add(item.getQuantidade());
            }
        }
        return total;
    }
 
    private void adicionarItem() {
        int posicao = comboLoteDescarte.getSelectedIndex();
        Lote lote;
        BigDecimal quantidade;
        BigDecimal jaAdicionado;
        BigDecimal total;
 
        if (posicao < 0) {
            avisar("Não há lotes disponíveis para este motivo.");
            return;
        }
        lote = lotes.get(posicao);
 
        try {
            quantidade = Formatos.lerQuantidade(textoQuantidadeDescarte.getText());
            descarteDao.validarItem(lote, motivoAtual, quantidade);
 
            // Se o lote já está na tabela, soma as quantidades em uma linha só
            jaAdicionado = quantidadeDoLote(lote.getId());
            total = quantidade.add(jaAdicionado);
            if (total.compareTo(lote.getSaldoAtual()) > 0) {
                throw new IllegalStateException("Saldo insuficiente no lote " + lote.getId()
                        + ". Ainda é possível descartar "
                        + Formatos.quantidade(lote.getSaldoAtual().subtract(jaAdicionado))
                        + " " + lote.getProduto().getUnidadeMedida() + ".");
            }
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
 
        itens.removeIf(item -> item.getLote().getId() == lote.getId());
        itens.add(new ItemDescarte(0, total, lote));
        mostrarItens();
        carregarLotes();
        textoQuantidadeDescarte.setText("");
        textoQuantidadeDescarte.requestFocusInWindow();
    }
 
    private void removerItem() {
        int linha = tabelaItensDescarte.getSelectedRow();
 
        if (linha < 0) {
            avisar("Selecione um item na tabela.");
            return;
        }
        itens.remove(tabelaItensDescarte.convertRowIndexToModel(linha));
        mostrarItens();
        carregarLotes();
    }
 
    private void mostrarItens() {
        DefaultTableModel modelo = (DefaultTableModel) tabelaItensDescarte.getModel();
 
        modelo.setRowCount(0);
        for (ItemDescarte item : itens) {
            modelo.addRow(new Object[] {
                item.getLote().getId(),
                Formatos.produto(item.getLote().getProduto()),
                Formatos.quantidade(item.getQuantidade()),
                Formatos.data(item.getLote().getDataValidade())
            });
        }
    }
 
    private void salvar() {
        Descarte descarte;
 
        try {
            descarte = new Descarte(0,
                    Formatos.lerData(textoDataDescarte.getText(), "data do descarte"), motivoAtual);
            for (ItemDescarte item : itens) {
                descarte.adicionarItem(item);
            }
            descarteDao.registrar(descarte);
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
 
        JOptionPane.showMessageDialog(this, "Descarte " + descarte.getId() + " registrado com sucesso!");
        limparFormulario();
        carregarHistorico();
    }
 
    // Esvazia o formulário, volta ao primeiro motivo e sugere a data de hoje
    private void limparFormulario() {
        textoDataDescarte.setText(Formatos.data(LocalDate.now()));
        textoQuantidadeDescarte.setText("");
        itens.clear();
        mostrarItens();
 
        ignorarTrocaDeMotivo = true;
        comboMotivoDescarte.setSelectedIndex(0);
        ignorarTrocaDeMotivo = false;
        motivoAtual = (String) comboMotivoDescarte.getSelectedItem();
 
        carregarLotes();
    }
 
    // ---------- Aba Listar ----------
 
    private void carregarHistorico() {
        DefaultTableModel modelo = (DefaultTableModel) tabelaDescartes.getModel();
        String procurado = Formatos.semAcentos(textoBuscarDescarte.getText().trim());
        List<Descarte> descartes;
        String texto;
 
        modelo.setRowCount(0);
        descartesListados.clear();
 
        try {
            descartes = descarteDao.listar();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
 
        for (Descarte descarte : descartes) {
            // A busca olha o código, a data, o motivo e o nome dos produtos
            texto = descarte.getId() + " " + Formatos.data(descarte.getDataDescarte()) + " " + descarte.getMotivo();
            for (ItemDescarte item : descarte.getItens()) {
                texto += " " + item.getLote().getProduto().getNome();
            }
 
            if (Formatos.semAcentos(texto).contains(procurado)) {
                descartesListados.add(descarte);
                modelo.addRow(new Object[] {
                    descarte.getId(),
                    Formatos.data(descarte.getDataDescarte()),
                    descarte.getMotivo(),
                    descarte.getItens().size()
                });
            }
        }
    }
 
    private void verDetalhes() {
        int linha = tabelaDescartes.getSelectedRow();
        Descarte descarte;
        String texto;
 
        if (linha < 0) {
            avisar("Selecione um descarte na tabela.");
            return;
        }
 
        descarte = descartesListados.get(tabelaDescartes.convertRowIndexToModel(linha));
        texto = "Descarte " + descarte.getId() + " - " + Formatos.data(descarte.getDataDescarte())
                + "\nMotivo: " + descarte.getMotivo() + "\n";
        for (ItemDescarte item : descarte.getItens()) {
            texto += "\nLote " + item.getLote().getId() + ": " + item.getLote().getProduto().getNome()
                    + " | quantidade " + Formatos.quantidade(item.getQuantidade())
                    + " | validade " + Formatos.data(item.getLote().getDataValidade());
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

        abasDescarte = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        textoDataDescarte = new javax.swing.JFormattedTextField();
        jLabel2 = new javax.swing.JLabel();
        comboMotivoDescarte = new javax.swing.JComboBox<>();
        jLabel3 = new javax.swing.JLabel();
        comboLoteDescarte = new javax.swing.JComboBox<>();
        jLabel4 = new javax.swing.JLabel();
        textoQuantidadeDescarte = new javax.swing.JTextField();
        botaoAdicionarItemDescarte = new javax.swing.JButton();
        jScrollPane2 = new javax.swing.JScrollPane();
        tabelaItensDescarte = new javax.swing.JTable();
        botaoRemoverItemDescarte = new javax.swing.JButton();
        botaoSalvarDescarte = new javax.swing.JButton();
        botaoLimparDescarte = new javax.swing.JButton();
        botaoVoltarCadastroDescarte = new javax.swing.JButton();
        jPanel2 = new javax.swing.JPanel();
        jLabel5 = new javax.swing.JLabel();
        textoBuscarDescarte = new javax.swing.JTextField();
        botaoBuscarDescarte = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tabelaDescartes = new javax.swing.JTable();
        botaoDetalhesDescarte = new javax.swing.JButton();
        botaoVoltarListagemDescarte = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel1.setText("Data:");

        try {
            textoDataDescarte.setFormatterFactory(new javax.swing.text.DefaultFormatterFactory(new javax.swing.text.MaskFormatter("##/##/####")));
        } catch (java.text.ParseException ex) {
            ex.printStackTrace();
        }

        jLabel2.setText("Motivo:");

        comboMotivoDescarte.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Vencido", "Impróprio para consumo" }));

        jLabel3.setText("Lote:");

        comboLoteDescarte.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        jLabel4.setText("Quantidade:");

        textoQuantidadeDescarte.setBackground(new java.awt.Color(204, 204, 204));

        botaoAdicionarItemDescarte.setText("Adicionar Item");

        tabelaItensDescarte.setModel(new javax.swing.table.DefaultTableModel(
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
        tabelaItensDescarte.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane2.setViewportView(tabelaItensDescarte);

        botaoRemoverItemDescarte.setText("Remover Item");

        botaoSalvarDescarte.setText("Salvar Descarte");

        botaoLimparDescarte.setText("Limpar");

        botaoVoltarCadastroDescarte.setText("Voltar");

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
                                    .addComponent(jLabel1)
                                    .addComponent(jLabel2)
                                    .addComponent(jLabel3)
                                    .addComponent(jLabel4))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(textoDataDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(comboMotivoDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(comboLoteDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(textoQuantidadeDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(botaoAdicionarItemDescarte)))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(botaoRemoverItemDescarte))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(botaoSalvarDescarte)
                        .addGap(18, 18, 18)
                        .addComponent(botaoLimparDescarte)
                        .addGap(18, 18, 18)
                        .addComponent(botaoVoltarCadastroDescarte)))
                .addContainerGap(107, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(textoDataDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(comboMotivoDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(comboLoteDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(textoQuantidadeDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(botaoAdicionarItemDescarte)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 149, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(botaoRemoverItemDescarte)
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoSalvarDescarte)
                    .addComponent(botaoLimparDescarte)
                    .addComponent(botaoVoltarCadastroDescarte))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        abasDescarte.addTab("Descarte", jPanel1);

        jLabel5.setText("Buscar:");

        textoBuscarDescarte.setBackground(new java.awt.Color(204, 204, 204));

        botaoBuscarDescarte.setText("Buscar");

        tabelaDescartes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Código", "Data", "Motivo", "Total de Itens"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tabelaDescartes.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane1.setViewportView(tabelaDescartes);

        botaoDetalhesDescarte.setText("Ver detalhes");

        botaoVoltarListagemDescarte.setText("Voltar");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(77, 77, 77)
                .addComponent(jLabel5)
                .addGap(18, 18, 18)
                .addComponent(textoBuscarDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(botaoBuscarDescarte)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(35, 35, 35)
                .addComponent(botaoDetalhesDescarte)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 111, Short.MAX_VALUE)
                .addComponent(botaoVoltarListagemDescarte)
                .addGap(86, 86, 86))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(textoBuscarDescarte, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(botaoBuscarDescarte))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 176, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoDetalhesDescarte)
                    .addComponent(botaoVoltarListagemDescarte))
                .addContainerGap(226, Short.MAX_VALUE))
        );

        abasDescarte.addTab("Listar", jPanel2);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasDescarte)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasDescarte)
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
        java.awt.EventQueue.invokeLater(() -> new TelaDescarte().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTabbedPane abasDescarte;
    private javax.swing.JButton botaoBuscarDescarte;
    private javax.swing.JButton botaoAdicionarItemDescarte;
    private javax.swing.JButton botaoDetalhesDescarte;
    private javax.swing.JButton botaoLimparDescarte;
    private javax.swing.JButton botaoRemoverItemDescarte;
    private javax.swing.JButton botaoSalvarDescarte;
    private javax.swing.JButton botaoVoltarCadastroDescarte;
    private javax.swing.JButton botaoVoltarListagemDescarte;
    private javax.swing.JComboBox<String> comboLoteDescarte;
    private javax.swing.JComboBox<String> comboMotivoDescarte;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable tabelaDescartes;
    private javax.swing.JTable tabelaItensDescarte;
    private javax.swing.JTextField textoBuscarDescarte;
    private javax.swing.JFormattedTextField textoDataDescarte;
    private javax.swing.JTextField textoQuantidadeDescarte;
    // End of variables declaration//GEN-END:variables
}
