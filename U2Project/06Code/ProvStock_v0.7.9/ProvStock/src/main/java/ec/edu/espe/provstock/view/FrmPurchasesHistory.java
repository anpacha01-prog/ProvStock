package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.PurchasingManager;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseDetail;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Supplier;
import ec.edu.espe.provstock.utils.Formats;
import java.awt.Color;
import java.awt.Component;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * History of purchases (RF06), as a JFrame Form (owner and warehouse clerk): the purchases by
 * date, supplier and invoice number, the total of the listed ones, and the products and costs of
 * the selected one. It only reads: a registered purchase can not be changed (BR-04).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmPurchasesHistory extends javax.swing.JFrame {

    private final PurchasingManager purchasingManager;
    private final List<Purchase> shownPurchases = new ArrayList<>();

    /**
     * Creates new form FrmPurchasesHistory
     */
    public FrmPurchasesHistory(AppContext context) {
        this.purchasingManager = context.getPurchasingManager();
        context.getAccessManager().requirePermission(Role.REGISTER_PURCHASE);
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        prepareComponents();
        showAllPurchases();
        context.onRestore(this, () -> {
            fillSuppliers();
            searchPurchases();
        });
    }

    private void prepareComponents() {
        fillSuppliers();
        for (JTable table : new JTable[]{tblPurchases, tblDetail}) {
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setRowHeight(24);
            table.setFillsViewportHeight(true);
            table.getTableHeader().setReorderingAllowed(false);
        }
        tblPurchases.setDefaultRenderer(Object.class, new NumberRenderer(new int[]{0, 1, 3, 5}, new int[]{5}));
        tblDetail.setDefaultRenderer(Object.class, new NumberRenderer(new int[]{1, 2, 3}, new int[]{1, 2, 3}));
        SwingSupport.setColumnWidths(tblPurchases, 50, 124, 170, 112, 80, 80);
        SwingSupport.setColumnWidths(tblDetail, 160, 72, 78, 78);
        tblPurchases.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                int row = SwingSupport.selectedModelRow(tblPurchases);
                showPurchase(row < 0 ? null : shownPurchases.get(row));
            }
        });
    }

    /**
     * All the suppliers, also the inactive ones, because their old purchases are kept.
     */
    private void fillSuppliers() {
        SwingSupport.fillCombo(cmbSupplier, purchasingManager.getAllSuppliers().toArray(new Supplier[0]), "");
        cmbSupplier.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                    boolean cellHasFocus) {
                String text = value instanceof Supplier supplier ? supplier.getName() : "Todos los proveedores";
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
    }

    // =====================================================================
    // Search
    // =====================================================================
    private void showAllPurchases() {
        txtStartDate.setText("");
        txtEndDate.setText("");
        txtInvoice.setText("");
        cmbSupplier.setSelectedIndex(0);
        searchPurchases();
    }

    private void searchPurchases() {
        SwingSupport.runSafely(this, () -> loadTable(purchasingManager.searchPurchases(
                SwingSupport.toOptionalDate(txtStartDate.getText(), "Desde"),
                SwingSupport.toOptionalDate(txtEndDate.getText(), "Hasta"),
                SwingSupport.selected(cmbSupplier), txtInvoice.getText())));
    }

    private void loadTable(List<Purchase> purchases) {
        SwingSupport.clearSelection(tblPurchases);
        shownPurchases.clear();
        shownPurchases.addAll(purchases);
        DefaultTableModel model = (DefaultTableModel) tblPurchases.getModel();
        model.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        for (Purchase purchase : purchases) {
            model.addRow(new Object[]{String.format("%04d", purchase.getNumber()),
                Formats.dateTime(purchase.getDateTime()), purchase.getSupplier().getName(), invoiceText(purchase),
                purchase.getRegisteredBy().getUsername(), SwingSupport.money(purchase.getTotal())});
            total = total.add(purchase.getTotal());
        }
        lblSummary.setText(String.format("Compras %d · total %s", purchases.size(), SwingSupport.money(total)));
        showPurchase(null);
    }

    private static String invoiceText(Purchase purchase) {
        String invoice = purchase.getSupplierInvoiceNumber();
        return invoice.isEmpty() ? "Sin factura" : invoice;
    }

    // =====================================================================
    // Detail of the selected purchase
    // =====================================================================
    private void showPurchase(Purchase purchase) {
        DefaultTableModel model = (DefaultTableModel) tblDetail.getModel();
        model.setRowCount(0);
        if (purchase == null) {
            lblDetailTitle.setText("Detalle de la compra");
            lblDetailInfo.setText(shownPurchases.isEmpty() ? "No hay compras con esos filtros"
                    : "Seleccione una compra de la tabla");
            lblDetailTotal.setText(" ");
            return;
        }
        lblDetailTitle.setText(String.format("Compra Nº %04d", purchase.getNumber()));
        lblDetailInfo.setText("<html>" + purchase.getSupplier().getName() + " · RUC " + purchase.getSupplier().getRuc()
                + "<br>" + Formats.dateTime(purchase.getDateTime()) + " · registró "
                + purchase.getRegisteredBy().getFullName() + "<br>Factura: " + invoiceText(purchase) + "</html>");
        for (PurchaseDetail detail : purchase.getDetails()) {
            model.addRow(new Object[]{detail.getProduct().getName(),
                SwingSupport.number(detail.getQuantity()) + " " + detail.getProduct().getUnitOfMeasure().getSymbol(),
                SwingSupport.money(detail.getUnitCost()), SwingSupport.money(detail.calculateSubtotal())});
        }
        lblDetailTotal.setText("Total " + SwingSupport.money(purchase.getTotal()));
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlHeader = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        pnlAccent = new javax.swing.JPanel();
        lblStartDate = new javax.swing.JLabel();
        txtStartDate = new javax.swing.JTextField();
        lblEndDate = new javax.swing.JLabel();
        txtEndDate = new javax.swing.JTextField();
        lblSupplier = new javax.swing.JLabel();
        cmbSupplier = new javax.swing.JComboBox<>();
        lblInvoice = new javax.swing.JLabel();
        txtInvoice = new javax.swing.JTextField();
        btnSearch = new javax.swing.JButton();
        btnShowAll = new javax.swing.JButton();
        lblDateHint = new javax.swing.JLabel();
        scrPurchases = new javax.swing.JScrollPane();
        tblPurchases = new javax.swing.JTable();
        lblSummary = new javax.swing.JLabel();
        lblDetailTitle = new javax.swing.JLabel();
        lblDetailInfo = new javax.swing.JLabel();
        scrDetail = new javax.swing.JScrollPane();
        tblDetail = new javax.swing.JTable();
        lblDetailTotal = new javax.swing.JLabel();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Historial de compras");

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Historial de compras");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Consulte las compras registradas, su factura y el detalle de productos y costos (UC-15, RF06)");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1008, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1008, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
        );
        pnlHeaderLayout.setVerticalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(6, 6, 6)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 28, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(36, 36, 36)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 8, Short.MAX_VALUE))
        );

        pnlAccent.setBackground(new java.awt.Color(234, 88, 12));

        javax.swing.GroupLayout pnlAccentLayout = new javax.swing.GroupLayout(pnlAccent);
        pnlAccent.setLayout(pnlAccentLayout);
        pnlAccentLayout.setHorizontalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1040, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 4, Short.MAX_VALUE)
        );

        lblStartDate.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblStartDate.setText("Desde:");

        txtStartDate.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtStartDate.setText("");
        txtStartDate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                searchActionPerformed(evt);
            }
        });

        lblEndDate.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblEndDate.setText("Hasta:");

        txtEndDate.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtEndDate.setText("");
        txtEndDate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                searchActionPerformed(evt);
            }
        });

        lblSupplier.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblSupplier.setText("Proveedor:");


        lblInvoice.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblInvoice.setText("Factura:");

        txtInvoice.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtInvoice.setText("");
        txtInvoice.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                searchActionPerformed(evt);
            }
        });

        btnSearch.setBackground(new java.awt.Color(234, 88, 12));
        btnSearch.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setText("Buscar");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                searchActionPerformed(evt);
            }
        });

        btnShowAll.setText("Mostrar todas");
        btnShowAll.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnShowAllActionPerformed(evt);
            }
        });

        lblDateHint.setFont(new java.awt.Font("Inter", 0, 11)); // NOI18N
        lblDateHint.setForeground(new java.awt.Color(82, 82, 82));
        lblDateHint.setText("Fechas: dd/mm/aaaa");

        tblPurchases.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "N.º", "Fecha", "Proveedor", "Factura", "Registró", "Total"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrPurchases.setViewportView(tblPurchases);

        lblSummary.setFont(new java.awt.Font("JetBrains Mono", 1, 12)); // NOI18N
        lblSummary.setForeground(new java.awt.Color(17, 17, 17));
        lblSummary.setText(" ");

        lblDetailTitle.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        lblDetailTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblDetailTitle.setText("Detalle de la compra");

        lblDetailInfo.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblDetailInfo.setForeground(new java.awt.Color(82, 82, 82));
        lblDetailInfo.setText("Seleccione una compra de la tabla");

        tblDetail.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Producto", "Cantidad", "Costo unit.", "Subtotal"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrDetail.setViewportView(tblDetail);

        lblDetailTotal.setFont(new java.awt.Font("JetBrains Mono", 1, 14)); // NOI18N
        lblDetailTotal.setForeground(new java.awt.Color(17, 17, 17));
        lblDetailTotal.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblDetailTotal.setText(" ");

        btnClose.setText("Cerrar");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 1040, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 1040, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 918, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(txtStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 918, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(130, 130, 130)
                .addComponent(lblEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 800, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(130, 130, 130)
                .addComponent(txtEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 800, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(248, 248, 248)
                .addComponent(lblSupplier, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 542, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(248, 248, 248)
                .addComponent(cmbSupplier, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 542, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(506, 506, 506)
                .addComponent(lblInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 384, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(506, 506, 506)
                .addComponent(txtInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 384, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(664, 664, 664)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 286, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(762, 762, 762)
                .addComponent(btnShowAll, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 158, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(890, 890, 890)
                .addComponent(lblDateHint, javax.swing.GroupLayout.PREFERRED_SIZE, 138, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrPurchases, javax.swing.GroupLayout.PREFERRED_SIZE, 616, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 412, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblSummary, javax.swing.GroupLayout.PREFERRED_SIZE, 616, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 412, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(640, 640, 640)
                .addComponent(lblDetailTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 388, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(640, 640, 640)
                .addComponent(lblDetailInfo, javax.swing.GroupLayout.PREFERRED_SIZE, 388, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(640, 640, 640)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 388, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(640, 640, 640)
                .addComponent(lblDetailTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 388, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(938, 938, 938)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 496, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(64, 64, 64)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 492, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 462, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(100, 100, 100)
                .addComponent(txtStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 434, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 462, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(100, 100, 100)
                .addComponent(txtEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 434, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblSupplier, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 462, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(100, 100, 100)
                .addComponent(cmbSupplier, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 434, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 462, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(100, 100, 100)
                .addComponent(txtInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 434, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(100, 100, 100)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 434, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(100, 100, 100)
                .addComponent(btnShowAll, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 434, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(103, 103, 103)
                .addComponent(lblDateHint, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 437, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(138, 138, 138)
                .addComponent(scrPurchases, javax.swing.GroupLayout.PREFERRED_SIZE, 364, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 58, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(512, 512, 512)
                .addComponent(lblSummary, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 24, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(138, 138, 138)
                .addComponent(lblDetailTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 398, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(164, 164, 164)
                .addComponent(lblDetailInfo, javax.swing.GroupLayout.PREFERRED_SIZE, 52, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 344, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(222, 222, 222)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 240, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 98, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(470, 470, 470)
                .addComponent(lblDetailTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 58, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(516, 516, 516)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAllActionPerformed
        showAllPurchases();
    }//GEN-LAST:event_btnShowAllActionPerformed

    private void searchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_searchActionPerformed
        searchPurchases();
    }//GEN-LAST:event_searchActionPerformed

    /**
     * Numbers, dates and invoices in JetBrains Mono; quantities and money to the right.
     */
    private static class NumberRenderer extends DefaultTableCellRenderer {

        private final int[] monoColumns;
        private final int[] rightColumns;

        NumberRenderer(int[] monoColumns, int[] rightColumns) {
            this.monoColumns = monoColumns;
            this.rightColumns = rightColumns;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            component.setFont(ReportTable.contains(monoColumns, modelColumn) ? SwingSupport.MONOSPACED_FONT
                    : table.getFont());
            setHorizontalAlignment(ReportTable.contains(rightColumns, modelColumn) ? RIGHT : LEFT);
            if (!isSelected) {
                component.setBackground(Color.WHITE);
                component.setForeground(SwingSupport.INK);
            }
            return component;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.Supplier> cmbSupplier;
    private javax.swing.JLabel lblDateHint;
    private javax.swing.JLabel lblDetailInfo;
    private javax.swing.JLabel lblDetailTitle;
    private javax.swing.JLabel lblDetailTotal;
    private javax.swing.JLabel lblEndDate;
    private javax.swing.JLabel lblInvoice;
    private javax.swing.JLabel lblStartDate;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblSummary;
    private javax.swing.JLabel lblSupplier;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JScrollPane scrDetail;
    private javax.swing.JScrollPane scrPurchases;
    private javax.swing.JTable tblDetail;
    private javax.swing.JTable tblPurchases;
    private javax.swing.JTextField txtEndDate;
    private javax.swing.JTextField txtInvoice;
    private javax.swing.JTextField txtStartDate;
    // End of variables declaration//GEN-END:variables
}
