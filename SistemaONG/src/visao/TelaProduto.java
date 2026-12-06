/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package visao;

import dao.LoteDao;
import dao.ProdutoDao;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import models.Lote;
import models.Produto;

/**
 *
 * @author davit
 */
public class TelaProduto extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(TelaProduto.class.getName());

    // Acesso aos dados dos produtos (produtos.csv)
    private final ProdutoDao produtoDao = new ProdutoDao();
    private final LoteDao loteDao = new LoteDao();
 
    // Produto que está sendo editado (null = cadastrando um produto novo)
    private Produto produtoEmEdicao = null;
 
    // Produtos exibidos na tabela, na mesma ordem das linhas
    private List<Produto> produtosListados = new ArrayList<>();
 
    /**
     * Creates new form telaProduto
     */
    public TelaProduto() {
        initComponents();
        configurarEventos();
        carregarTabela();
    }
    
    // ---------- Eventos ----------
 
    private void configurarEventos() {
        // Aba Cadastrar / Editar
        botaoSalvarProduto.addActionListener(e -> salvar());
        botaoLimparProduto.addActionListener(e -> limparFormulario());
        botaoCancelarProduto.addActionListener(e -> cancelar());
        botaoVoltarCadastro.addActionListener(e -> voltar());
        caixaSemCodigo.addActionListener(e -> atualizarCampoCodigo());
 
        // Aba Listar
        int[] larguras = {115, 200, 75, 115, 65, 60};
        for (int coluna = 0; coluna < larguras.length; coluna++) {
            tabelaListagemProdutos.getColumnModel().getColumn(coluna).setPreferredWidth(larguras[coluna]);
        }
        botaoEditarProduto.addActionListener(e -> editarSelecionado());
        botaoExcluirProduto.addActionListener(e -> excluirSelecionado());
        botaoVoltarListagem.addActionListener(e -> voltar());
 
        botaoBuscarProduto.addActionListener(e -> carregarTabela());
        textoBuscar.addActionListener(e -> carregarTabela());

        // Filtra a tabela enquanto o usuário digita no campo Buscar
        textoBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                carregarTabela();
            }
 
            @Override
            public void removeUpdate(DocumentEvent e) {
                carregarTabela();
            }
 
            @Override
            public void changedUpdate(DocumentEvent e) {
                carregarTabela();
            }
        });
 
        // Atualiza a tabela sempre que o usuário troca de aba
        abasProduto.addChangeListener(e -> carregarTabela());
    }
 
    // ---------- Aba Cadastrar / Editar ----------
 
    private void salvar() {
        int id = (produtoEmEdicao == null) ? 0 : produtoEmEdicao.getId();
        boolean semCodigo = caixaSemCodigo.isSelected();
        // Sem código de barras, o campo vai vazio e o DAO gera o código interno
        String codigo = semCodigo ? "" : textoEAN.getText().trim();
        Produto produto = new Produto(id,
                codigo,
                textoNome.getText().trim(),
                textoConteudoProduto.getText().trim(),
                textoMarcaProduto.getText().trim(),
                (String) Unidades.getSelectedItem());
        String mensagem;

        try {
            if (!semCodigo) {
                // Valida o código antes, para o aviso de prefixo só aparecer em códigos válidos
                produto.validarCodigo();
                if (!confirmarPrefixo(produto.getCodigo())) {
                    return;
                }
            }

            if (produtoEmEdicao == null) {
                if (semCodigo) {
                    produtoDao.cadastrarSemCodigo(produto);
                } else {
                    produtoDao.cadastrar(produto);
                }
                mensagem = "Produto cadastrado com sucesso!";
            } else {
                if (semCodigo) {
                    produtoDao.atualizarSemCodigo(produto);
                } else {
                    produtoDao.atualizar(produto);
                }
                mensagem = "Produto atualizado com sucesso!";
            }

            // Mostra o código gerado, para ele ser anotado no item
            if (ProdutoDao.codigoInterno(produto.getCodigo())) {
                mensagem += "\nCódigo interno: " + produto.getCodigo();
            }
            JOptionPane.showMessageDialog(this, mensagem);

            limparFormulario();
            carregarTabela();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
        }
    }

    // Item sem código de barras: o campo fica desativado e mostra o código interno, se já houver
    private void atualizarCampoCodigo() {
        boolean semCodigo = caixaSemCodigo.isSelected();
        boolean temCodigoInterno = produtoEmEdicao != null
                && ProdutoDao.codigoInterno(produtoEmEdicao.getCodigo());

        textoEAN.setEnabled(!semCodigo);
        if (semCodigo) {
            textoEAN.setText(temCodigoInterno ? produtoEmEdicao.getCodigo() : "");
        } else if (ProdutoDao.codigoInterno(textoEAN.getText())) {
            textoEAN.setText("");
        }
    }

    // RN03: prefixo 20 a 29 recebe código interno; EAN-13 que não começa com 789 ou 790 gera só um aviso
    private boolean confirmarPrefixo(String codigo) {
        boolean mudou = produtoEmEdicao == null || !produtoEmEdicao.getCodigo().equals(codigo);

        if (ProdutoDao.usaPrefixoDeLoja(codigo)) {
            if (mudou) {
                JOptionPane.showMessageDialog(this,
                        "Códigos que começam com 20 a 29 são de uso interno de lojas.\n"
                        + "O produto vai receber um código interno do sistema.");
            }
            return true;
        }
        if (codigo.length() == 13 && !codigo.startsWith("789") && !codigo.startsWith("790")) {
            int resposta = JOptionPane.showConfirmDialog(this,
                    "O código não começa com 789 ou 790 (prefixo do Brasil).\n"
                    + "Pode ser um produto importado. Deseja continuar?",
                    "Aviso", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            return resposta == JOptionPane.YES_OPTION;
        }
        return true;
    }

    // Limpa os campos e volta ao modo de cadastro de produto novo
    private void limparFormulario() {
        produtoEmEdicao = null;
        caixaSemCodigo.setSelected(false);
        textoEAN.setEnabled(true);
        textoEAN.setText("");
        textoNome.setText("");
        textoConteudoProduto.setText("");
        textoMarcaProduto.setText("");
        Unidades.setSelectedIndex(0);
        textoEAN.requestFocusInWindow();
    }
 
    private void cancelar() {
        limparFormulario();
        abasProduto.setSelectedIndex(1); // volta para a aba Listar
    }
 
    private void voltar() {
        // Por enquanto só fecha esta tela; depois será trocado para reabrir a TelaPrincipal
        dispose();
    }
 
    // ---------- Aba Listar ----------
 
    private void carregarTabela() {
        // Saldo de cada produto: soma de todos os lotes dele, inclusive vencidos
        Map<Integer, BigDecimal> saldos = new HashMap<>();

        try {
            produtosListados = produtoDao.buscarPorTexto(textoBuscar.getText());
            for (Lote lote : loteDao.listar()) {
                saldos.merge(lote.getProduto().getId(), lote.getSaldoAtual(), BigDecimal::add);
            }
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
 
        DefaultTableModel modelo = (DefaultTableModel) tabelaListagemProdutos.getModel();
        modelo.setRowCount(0);
        for (Produto produto : produtosListados) {
            modelo.addRow(new Object[] {
                produto.getCodigo(),
                produto.getNome(),
                produto.getConteudo(),
                produto.getMarca(),
                produto.getUnidadeMedida(),
                Formatos.quantidade(saldos.getOrDefault(produto.getId(), BigDecimal.ZERO))
            });
        }
    }
 
    private void editarSelecionado() {
        Produto produto = produtoSelecionado();
        if (produto == null) {
            return;
        }
 
        produtoEmEdicao = produto;
        caixaSemCodigo.setSelected(ProdutoDao.codigoInterno(produto.getCodigo()));
        textoEAN.setEnabled(!caixaSemCodigo.isSelected());
        textoEAN.setText(produto.getCodigo());
        textoNome.setText(produto.getNome());
        textoConteudoProduto.setText(produto.getConteudo());
        textoMarcaProduto.setText(produto.getMarca());
        Unidades.setSelectedItem(produto.getUnidadeMedida());
 
        abasProduto.setSelectedIndex(0); // vai para a aba Cadastrar / Editar
    }
 
    private void excluirSelecionado() {
        Produto produto = produtoSelecionado();
        if (produto == null) {
            return;
        }
 
        int resposta = JOptionPane.showConfirmDialog(this,
                "Deseja excluir o produto \"" + produto.getNome() + "\"?",
                "Confirmar exclusão", JOptionPane.YES_NO_OPTION);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
 
        try {
            produtoDao.excluir(produto.getId());
 
            // Se o produto excluído estava aberto para edição, limpa o formulário
            if (produtoEmEdicao != null && produtoEmEdicao.getId() == produto.getId()) {
                limparFormulario();
            }
            carregarTabela();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
        }
    }
 
    // Produto da linha selecionada na tabela (ou null, avisando o usuário)
    private Produto produtoSelecionado() {
        int linha = tabelaListagemProdutos.getSelectedRow();
        if (linha < 0) {
            JOptionPane.showMessageDialog(this, "Selecione um produto na tabela.",
                    "Atenção", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return produtosListados.get(tabelaListagemProdutos.convertRowIndexToModel(linha));
    }
 
    // ---------- Mensagens ----------
 
    private void tratarErro(RuntimeException e) {
        if (e instanceof UncheckedIOException) {
            JOptionPane.showMessageDialog(this,
                    "Não foi possível acessar os arquivos de dados.\n" + e.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Atenção", JOptionPane.WARNING_MESSAGE);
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

        jLabel2 = new javax.swing.JLabel();
        jPanel1 = new javax.swing.JPanel();
        abasProduto = new javax.swing.JTabbedPane();
        jPanel2 = new javax.swing.JPanel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        textoEAN = new javax.swing.JTextField();
        caixaSemCodigo = new javax.swing.JCheckBox();
        textoNome = new javax.swing.JTextField();
        Unidades = new javax.swing.JComboBox<>();
        botaoSalvarProduto = new javax.swing.JButton();
        botaoLimparProduto = new javax.swing.JButton();
        botaoCancelarProduto = new javax.swing.JButton();
        botaoVoltarCadastro = new javax.swing.JButton();
        textoMarcaProduto = new javax.swing.JTextField();
        jLabel7 = new javax.swing.JLabel();
        textoConteudoProduto = new javax.swing.JTextField();
        jPanel3 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        textoBuscar = new javax.swing.JTextField();
        botaoBuscarProduto = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tabelaListagemProdutos = new javax.swing.JTable();
        botaoEditarProduto = new javax.swing.JButton();
        botaoExcluirProduto = new javax.swing.JButton();
        botaoVoltarListagem = new javax.swing.JButton();

        jLabel2.setText("jLabel2");

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel3.setText("EAN: ");

        jLabel4.setText("Nome:");

        jLabel5.setText("Marca:");

        jLabel6.setText("Unidade:");

        textoEAN.setBackground(new java.awt.Color(204, 204, 204));

        caixaSemCodigo.setText("Sem código de barras");

        textoNome.setBackground(new java.awt.Color(204, 204, 204));

        Unidades.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "un", "pacote", "kg", "L" }));

        botaoSalvarProduto.setText("Salvar");

        botaoLimparProduto.setText("Limpar");

        botaoCancelarProduto.setText("Cancelar");

        botaoVoltarCadastro.setText("Voltar");

        textoMarcaProduto.setBackground(new java.awt.Color(204, 204, 204));
        textoMarcaProduto.addActionListener(this::textoMarcaProdutoActionPerformed);

        jLabel7.setText("Conteúdo:");

        textoConteudoProduto.setBackground(new java.awt.Color(204, 204, 204));

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(27, 27, 27)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(jLabel6)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(Unidades, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(caixaSemCodigo)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(botaoSalvarProduto)
                        .addGap(18, 18, 18)
                        .addComponent(botaoLimparProduto)
                        .addGap(18, 18, 18)
                        .addComponent(botaoCancelarProduto)
                        .addGap(18, 18, 18)
                        .addComponent(botaoVoltarCadastro))
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(textoNome, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(textoEAN, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(jLabel5)
                        .addGap(18, 18, 18)
                        .addComponent(textoMarcaProduto, javax.swing.GroupLayout.PREFERRED_SIZE, 82, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(jLabel7)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(textoConteudoProduto, javax.swing.GroupLayout.PREFERRED_SIZE, 79, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(27, Short.MAX_VALUE))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(26, 26, 26)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(textoEAN, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(caixaSemCodigo)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(textoNome, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 21, Short.MAX_VALUE)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel7)
                    .addComponent(textoConteudoProduto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(textoMarcaProduto, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(19, 19, 19)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel6, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(Unidades, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(31, 31, 31)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoSalvarProduto)
                    .addComponent(botaoLimparProduto)
                    .addComponent(botaoCancelarProduto)
                    .addComponent(botaoVoltarCadastro))
                .addGap(36, 36, 36))
        );

        abasProduto.addTab("Cadastrar / Editar", jPanel2);

        jLabel1.setText("Buscar:");

        textoBuscar.setBackground(new java.awt.Color(204, 204, 204));

        botaoBuscarProduto.setText("Buscar");

        tabelaListagemProdutos.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "EAN", "Nome", "Conteudo", "Marca", "Unidade", "Saldo"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tabelaListagemProdutos.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane1.setViewportView(tabelaListagemProdutos);

        botaoEditarProduto.setText("Editar");

        botaoExcluirProduto.setText("Excluir");

        botaoVoltarListagem.setText("Voltar");

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 640, Short.MAX_VALUE)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addGap(53, 53, 53)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(textoBuscar, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(botaoBuscarProduto)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addGap(45, 45, 45)
                .addComponent(botaoEditarProduto)
                .addGap(59, 59, 59)
                .addComponent(botaoExcluirProduto)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 63, Short.MAX_VALUE)
                .addComponent(botaoVoltarListagem)
                .addGap(17, 17, 17))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(textoBuscar, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(botaoBuscarProduto))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoEditarProduto)
                    .addComponent(botaoExcluirProduto)
                    .addComponent(botaoVoltarListagem))
                .addContainerGap(46, Short.MAX_VALUE))
        );

        abasProduto.addTab("Listar", jPanel3);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasProduto)
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasProduto)
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void textoMarcaProdutoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_textoMarcaProdutoActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_textoMarcaProdutoActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new TelaProduto().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JComboBox<String> Unidades;
    private javax.swing.JTabbedPane abasProduto;
    private javax.swing.JButton botaoBuscarProduto;
    private javax.swing.JButton botaoCancelarProduto;
    private javax.swing.JButton botaoEditarProduto;
    private javax.swing.JButton botaoExcluirProduto;
    private javax.swing.JButton botaoLimparProduto;
    private javax.swing.JButton botaoSalvarProduto;
    private javax.swing.JButton botaoVoltarCadastro;
    private javax.swing.JButton botaoVoltarListagem;
    private javax.swing.JCheckBox caixaSemCodigo;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tabelaListagemProdutos;
    private javax.swing.JTextField textoBuscar;
    private javax.swing.JTextField textoConteudoProduto;
    private javax.swing.JTextField textoEAN;
    private javax.swing.JTextField textoMarcaProduto;
    private javax.swing.JTextField textoNome;
    // End of variables declaration//GEN-END:variables
}
