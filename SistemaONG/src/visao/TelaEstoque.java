/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package visao;

import dao.LoteDao;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import models.Lote;
import models.Produto;

/**
 *
 * @author User
 */
public class TelaEstoque extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(TelaEstoque.class.getName());

    private static final int DIAS_ALERTA = 15;
 
    private static final Color COR_VENCIDO = new Color(255, 205, 205);
    private static final Color COR_ALERTA = new Color(255, 236, 179);
 
    // Acesso aos dados dos lotes
    private final LoteDao loteDao = new LoteDao();
 
    // Lotes exibidos na tabela, na mesma ordem das linhas
    private List<Lote> lotesListados = new ArrayList<>();
 
    /**
     * Creates new form telaEstoque
     */
    public TelaEstoque() {
        initComponents();
        configurarEventos();
        carregarEstoque();
    }
    
    // ---------- Eventos ----------
 
    private void configurarEventos() {
        botaoAtualizarEstoque.addActionListener(e -> carregarEstoque());
        botaoVoltarEstoque.addActionListener(e -> dispose());
 
        botaoBuscarEstoque.addActionListener(e -> carregarEstoque());
        textoBuscarEstoque.addActionListener(e -> carregarEstoque());

        // Filtra a tabela enquanto o usuário digita no campo Buscar
        textoBuscarEstoque.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                carregarEstoque();
            }
 
            @Override
            public void removeUpdate(DocumentEvent e) {
                carregarEstoque();
            }
 
            @Override
            public void changedUpdate(DocumentEvent e) {
                carregarEstoque();
            }
        });
 
        // Vermelho: lote vencido. Amarelo: vence em até DIAS_ALERTA dias (RF11 e RF12)
        tabelaEstoque.setToolTipText("Vermelho: lote vencido | Amarelo: vence em até " + DIAS_ALERTA + " dias");
        tabelaEstoque.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tabela, Object valor,
                    boolean selecionada, boolean foco, int linha, int coluna) {
                Component celula = super.getTableCellRendererComponent(tabela, valor, selecionada, foco, linha, coluna);
                int posicao = tabela.convertRowIndexToModel(linha);
 
                if (!selecionada && posicao < lotesListados.size()) {
                    Lote lote = lotesListados.get(posicao);
                    if (lote.estaVencido()) {
                        celula.setBackground(COR_VENCIDO);
                        celula.setForeground(Color.BLACK);
                    } else if (lote.diasParaVencer() <= DIAS_ALERTA) {
                        celula.setBackground(COR_ALERTA);
                        celula.setForeground(Color.BLACK);
                    } else {
                        celula.setBackground(tabela.getBackground());
                        celula.setForeground(tabela.getForeground());
                    }
                }
                return celula;
            }
        });
 
        // Quando o usuário volta para esta janela, o estoque é recarregado (pode ter mudado em outra tela)
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                carregarEstoque();
            }
        });
    }
 
    // ---------- Estoque (RF10) ----------
 
    private void carregarEstoque() {
        String procurado = Formatos.semAcentos(textoBuscarEstoque.getText().trim());
        List<Lote> encontrados = new ArrayList<>();
        List<Lote> lotes;
 
        try {
            // Só lotes com saldo, do que vence primeiro ao último (FEFO)
            lotes = loteDao.listarComSaldo();
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            tratarErro(e);
            return;
        }
 
        // A busca olha o número do lote e a descrição do produto
        for (Lote lote : lotes) {
            String texto = "lote " + lote.getId() + " " + descricao(lote.getProduto());
            if (Formatos.semAcentos(texto).contains(procurado)) {
                encontrados.add(lote);
            }
        }
        lotesListados = encontrados;
 
        DefaultTableModel modelo = (DefaultTableModel) tabelaEstoque.getModel();
        modelo.setRowCount(0);
        for (Lote lote : lotesListados) {
            modelo.addRow(new Object[] {
                lote.getId(),
                descricao(lote.getProduto()),
                Formatos.data(lote.getDataValidade()),
                diasRestantes(lote),
                Formatos.quantidade(lote.getSaldoAtual()),
                lote.getProduto().getUnidadeMedida()
            });
        }
    }
 
    private String diasRestantes(Lote lote) {
        long dias = lote.diasParaVencer();
 
        if (dias < 0) {
            return "Vencido";
        }
        if (dias == 0) {
            return "Vence hoje";
        }
        return String.valueOf(dias);
    }
 
    // Nome, conteúdo e marca, para distinguir produtos parecidos (a unidade já tem coluna própria)
    private String descricao(Produto produto) {
        String texto = produto.getNome();
 
        if (!produto.getConteudo().isEmpty()) {
            texto += " - " + produto.getConteudo();
        }
        if (!produto.getMarca().isEmpty()) {
            texto += " - " + produto.getMarca();
        }
        return texto;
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

        abasEstoque = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        textoBuscarEstoque = new javax.swing.JTextField();
        botaoBuscarEstoque = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tabelaEstoque = new javax.swing.JTable();
        botaoAtualizarEstoque = new javax.swing.JButton();
        botaoVoltarEstoque = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel1.setText("Buscar:");

        textoBuscarEstoque.setBackground(new java.awt.Color(204, 204, 204));

        botaoBuscarEstoque.setText("Buscar");

        tabelaEstoque.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "Lote", "Produto", "Validade", "Dias restantes", "Saldo", "Unidade"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tabelaEstoque.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane1.setViewportView(tabelaEstoque);

        botaoAtualizarEstoque.setText("Atualizar");

        botaoVoltarEstoque.setText("Voltar");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 600, Short.MAX_VALUE)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(jLabel1)
                .addGap(18, 18, 18)
                .addComponent(textoBuscarEstoque, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(botaoBuscarEstoque)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(botaoAtualizarEstoque)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 111, Short.MAX_VALUE)
                .addComponent(botaoVoltarEstoque)
                .addGap(18, 18, 18))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(textoBuscarEstoque, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(botaoBuscarEstoque))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 300, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(botaoAtualizarEstoque)
                    .addComponent(botaoVoltarEstoque))
                .addContainerGap())
        );

        abasEstoque.addTab("Lotes em estoque", jPanel1);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasEstoque)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(abasEstoque)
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
        java.awt.EventQueue.invokeLater(() -> new TelaEstoque().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTabbedPane abasEstoque;
    private javax.swing.JButton botaoBuscarEstoque;
    private javax.swing.JButton botaoAtualizarEstoque;
    private javax.swing.JButton botaoVoltarEstoque;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tabelaEstoque;
    private javax.swing.JTextField textoBuscarEstoque;
    // End of variables declaration//GEN-END:variables
}
