package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.PurchasingManager;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseDetail;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Supplier;
import java.awt.Color;
import java.awt.Component;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * UC-15 Register purchase (RF06), as a JFrame Form (owner and warehouse clerk).
 * 1. Choose an active supplier and, if there is one, the number of its invoice.
 * 2. Search the products (UC-06) and add them with the quantity and the unit cost (it starts
 *    with the current purchase cost of the product).
 * 3. Confirm: PurchasingManager gives the number and the date, and Inventory adds the stock
 *    (UC-11). The purchase is saved in MongoDB (purchase, purchaseDetail, stockMovement) and in
 *    the JSON backup.
 * From the stock alerts the window opens with the suggested products and quantities.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmPurchase extends javax.swing.JFrame {

    private final AppContext context;
    private final PurchasingManager purchasingManager;
    private final List<Product> foundProducts = new ArrayList<>();
    private Purchase purchase;

    /**
     * Creates new form FrmPurchase
     */
    public FrmPurchase(AppContext context) {
        this.context = context;
        this.purchasingManager = context.getPurchasingManager();
        context.getAccessManager().requirePermission(Role.REGISTER_PURCHASE);
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        prepareComponents();
        newPurchase();
        searchProducts();
        context.onRestore(this, this::showCurrentData);
    }

    /**
     * After a purchase that could not be saved: the same supplier and products with their
     * current data. The invoice number and what the user typed are kept.
     */
    private void showCurrentData() {
        Purchase previous = purchase;
        String invoice = txtInvoice.getText();
        fillSuppliers();
        if (previous == null) {
            newPurchase();
        } else {
            for (int i = 0; i < cmbSupplier.getItemCount(); i++) {
                if (cmbSupplier.getItemAt(i).getRuc().equals(previous.getSupplier().getRuc())) {
                    cmbSupplier.setSelectedIndex(i);
                }
            }
            newPurchase();
            for (PurchaseDetail detail : previous.getDetails()) {
                String code = detail.getProduct().getCode();
                if (purchase != null && context.getProductCatalog().isRegistered(code)) {
                    purchase.addProduct(context.getProductCatalog().findByCode(code), detail.getQuantity(),
                            detail.getUnitCost());
                }
            }
        }
        txtInvoice.setText(invoice);
        loadDetail();
        searchProducts();
    }

    private void fillSuppliers() {
        cmbSupplier.removeAllItems();
        for (Supplier supplier : purchasingManager.searchSuppliers("")) {
            cmbSupplier.addItem(supplier);
        }
    }

    private void prepareComponents() {
        fillSuppliers();
        cmbSupplier.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                    boolean cellHasFocus) {
                String text = value instanceof Supplier supplier ? supplier.getName() : "Sin proveedores activos";
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
        for (JTable table : new JTable[]{tblProducts, tblDetail}) {
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setRowHeight(24);
            table.setFillsViewportHeight(true);
            table.getTableHeader().setReorderingAllowed(false);
            table.setDefaultRenderer(Object.class, new NumberRenderer(table == tblProducts ? new int[]{2, 4}
                    : new int[]{2, 4, 5}));
        }
        SwingSupport.setColumnWidths(tblProducts, 80, 230, 60, 50, 90);
        SwingSupport.setColumnWidths(tblDetail, 80, 200, 70, 50, 80, 80);
        tblProducts.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                int row = SwingSupport.selectedModelRow(tblProducts);
                if (row >= 0) {
                    Product product = foundProducts.get(row);
                    txtUnitCost.setText(product.getPurchaseCost().toPlainString());
                    if (txtQuantity.getText().isBlank()) {
                        txtQuantity.setText("1");
                    }
                }
            }
        });
        tblProducts.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    addProduct();
                }
            }
        });
        showSupplierInfo();
    }

    private void newPurchase() {
        Supplier supplier = SwingSupport.selected(cmbSupplier);
        purchase = supplier == null ? null : new Purchase(supplier, context.getAccessManager().getCurrentUser(), "");
        txtInvoice.setText("");
        txtQuantity.setText("");
        txtUnitCost.setText("");
        loadDetail();
    }

    private void showSupplierInfo() {
        Supplier supplier = SwingSupport.selected(cmbSupplier);
        lblSupplierInfo.setText(supplier == null ? "Registre un proveedor en Compras > Gestionar proveedores."
                : "RUC " + supplier.getRuc() + (supplier.getContactPerson() == null || supplier.getContactPerson().isEmpty()
                ? "" : "  ·  " + supplier.getContactPerson()) + (supplier.getPhone() == null ? "" : "  ·  "
                + supplier.getPhone()));
    }

    /**
     * Another supplier: the products already added are kept for the new supplier.
     */
    private void changeSupplier() {
        showSupplierInfo();
        Supplier supplier = SwingSupport.selected(cmbSupplier);
        if (purchase == null || supplier == null || purchase.getSupplier() == supplier) {
            if (purchase == null && supplier != null) {
                newPurchase();
            }
            return;
        }
        Purchase changed = new Purchase(supplier, context.getAccessManager().getCurrentUser(), "");
        for (PurchaseDetail detail : purchase.getDetails()) {
            changed.addProduct(detail.getProduct(), detail.getQuantity(), detail.getUnitCost());
        }
        purchase = changed;
        loadDetail();
    }

    // =====================================================================
    // Products
    // =====================================================================
    private void searchProducts() {
        SwingSupport.clearSelection(tblProducts);
        foundProducts.clear();
        foundProducts.addAll(context.getProductCatalog().search(txtSearchProduct.getText().trim(), null));
        DefaultTableModel model = (DefaultTableModel) tblProducts.getModel();
        model.setRowCount(0);
        for (Product product : foundProducts) {
            model.addRow(new Object[]{product.getCode(), product.getName(),
                SwingSupport.number(product.getCurrentStock()), product.getUnitOfMeasure().getSymbol(),
                SwingSupport.money(product.getPurchaseCost())});
        }
    }

    private void addProduct() {
        if (purchase == null) {
            SwingSupport.showError(this, "No hay proveedores activos.");
            return;
        }
        int row = SwingSupport.selectedModelRow(tblProducts);
        if (row < 0) {
            SwingSupport.showError(this, "Seleccione un producto de la tabla.");
            return;
        }
        Product product = foundProducts.get(row);
        if (SwingSupport.runSafely(this, () -> purchase.addProduct(product,
                SwingSupport.toDouble(txtQuantity.getText(), "Cantidad"),
                SwingSupport.toMoney(txtUnitCost.getText(), "Costo unitario", false)))) {
            txtQuantity.setText("");
            txtUnitCost.setText("");
            loadDetail();
            txtSearchProduct.requestFocusInWindow();
        }
    }

    /**
     * Called from the stock alerts: adds each product with its suggested quantity and its
     * current purchase cost.
     */
    public void addSuggestedProducts(List<Product> products) {
        if (purchase == null) {
            SwingSupport.showError(this, "No hay proveedores activos.");
            return;
        }
        SwingSupport.runSafely(this, () -> {
            for (Product product : products) {
                double quantity = product.getSuggestedOrderQuantity();
                if (!product.getUnitOfMeasure().isValidQuantity(quantity)) {
                    quantity = Math.ceil(quantity);
                }
                if (quantity > 0) {
                    purchase.addProduct(product, quantity, product.getPurchaseCost());
                }
            }
        });
        loadDetail();
    }

    private void removeLine() {
        int row = SwingSupport.selectedModelRow(tblDetail);
        if (row < 0) {
            SwingSupport.showError(this, "Seleccione un producto del detalle.");
            return;
        }
        purchase.removeDetail(purchase.getDetails().get(row));
        loadDetail();
    }

    private void loadDetail() {
        SwingSupport.clearSelection(tblDetail);
        DefaultTableModel model = (DefaultTableModel) tblDetail.getModel();
        model.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        if (purchase != null) {
            for (PurchaseDetail detail : purchase.getDetails()) {
                Product product = detail.getProduct();
                model.addRow(new Object[]{product.getCode(), product.getName(), SwingSupport.number(detail.getQuantity()),
                    product.getUnitOfMeasure().getSymbol(), SwingSupport.money(detail.getUnitCost()),
                    SwingSupport.money(detail.calculateSubtotal())});
            }
            total = purchase.calculateTotal();
        }
        lblTotal.setText(SwingSupport.money(total));
        btnConfirm.setEnabled(purchase != null && !purchase.getDetails().isEmpty());
        btnRemove.setEnabled(purchase != null && !purchase.getDetails().isEmpty());
    }

    // =====================================================================
    // Confirm / cancel
    // =====================================================================
    private void confirmPurchase() {
        if (purchase == null || purchase.getDetails().isEmpty()) {
            SwingSupport.showError(this, "Agregue al menos un producto.");
            return;
        }
        if (!SwingSupport.runSafely(this, () -> purchasingManager.checkInvoice(purchase.getSupplier(),
                txtInvoice.getText()))) {
            txtInvoice.requestFocusInWindow();
            return;
        }
        Purchase toRegister = new Purchase(purchase.getSupplier(), context.getAccessManager().getCurrentUser(),
                SwingSupport.optional(txtInvoice.getText()));
        for (PurchaseDetail detail : purchase.getDetails()) {
            toRegister.addProduct(detail.getProduct(), detail.getQuantity(), detail.getUnitCost());
        }
        if (!SwingSupport.confirm(this, "¿Registrar la compra a " + toRegister.getSupplier().getName() + " por "
                + SwingSupport.money(toRegister.calculateTotal()) + "?\nEl stock de " + toRegister.getDetails().size()
                + " producto(s) va a subir.")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> purchasingManager.registerPurchase(toRegister));
        if (done) {
            SwingSupport.showInfo(this, String.format("Compra Nº %04d registrada por %s.%nEl stock ya se actualizó.",
                    toRegister.getNumber(), SwingSupport.money(toRegister.getTotal())) + costText(toRegister));
            newPurchase();
            searchProducts();
        }
    }

    /**
     * The new purchase cost of each product, and a warning for the ones that are now sold below cost.
     */
    private static String costText(Purchase registered) {
        Set<Product> products = new LinkedHashSet<>();
        for (PurchaseDetail detail : registered.getDetails()) {
            products.add(detail.getProduct());
        }
        StringBuilder text = new StringBuilder("\n\nCosto de compra (promedio con el stock que había):");
        for (Product product : products) {
            text.append("\n").append(product.getCode()).append(": ").append(SwingSupport.money(product.getPurchaseCost()));
            if (product.isSoldBelowCost()) {
                text.append("  ▲ el precio de venta (").append(SwingSupport.money(product.getSalePrice()))
                        .append(") quedó bajo el costo");
            }
        }
        return text.toString();
    }

    private void cancelPurchase() {
        if (purchase != null && !purchase.getDetails().isEmpty()
                && !SwingSupport.confirm(this, "¿Descartar la compra que no se ha confirmado?")) {
            return;
        }
        dispose();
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
        lblStep1 = new javax.swing.JLabel();
        cmbSupplier = new javax.swing.JComboBox<>();
        lblInvoice = new javax.swing.JLabel();
        txtInvoice = new javax.swing.JTextField();
        lblSupplierInfo = new javax.swing.JLabel();
        lblStep2 = new javax.swing.JLabel();
        txtSearchProduct = new javax.swing.JTextField();
        btnSearchProduct = new javax.swing.JButton();
        scrProducts = new javax.swing.JScrollPane();
        tblProducts = new javax.swing.JTable();
        lblQuantity = new javax.swing.JLabel();
        txtQuantity = new javax.swing.JTextField();
        lblUnitCost = new javax.swing.JLabel();
        txtUnitCost = new javax.swing.JTextField();
        btnAdd = new javax.swing.JButton();
        lblStep3 = new javax.swing.JLabel();
        scrDetail = new javax.swing.JScrollPane();
        tblDetail = new javax.swing.JTable();
        btnRemove = new javax.swing.JButton();
        lblTotalTitle = new javax.swing.JLabel();
        lblTotal = new javax.swing.JLabel();
        pnlFooterLine = new javax.swing.JPanel();
        btnCancel = new javax.swing.JButton();
        btnConfirm = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("Registrar compra");
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Registrar compra");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Elegir proveedor, agregar productos con su costo y confirmar: el stock sube (UC-15)");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1088, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1088, javax.swing.GroupLayout.PREFERRED_SIZE)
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
            .addGap(0, 1120, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 4, Short.MAX_VALUE)
        );

        lblStep1.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblStep1.setForeground(new java.awt.Color(17, 17, 17));
        lblStep1.setText("1 · Proveedor");

        cmbSupplier.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbSupplierActionPerformed(evt);
            }
        });

        lblInvoice.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblInvoice.setForeground(new java.awt.Color(82, 82, 82));
        lblInvoice.setText("N.º factura (opcional)");

        txtInvoice.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtInvoice.setText("");

        lblSupplierInfo.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblSupplierInfo.setForeground(new java.awt.Color(82, 82, 82));
        lblSupplierInfo.setText(" ");

        lblStep2.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblStep2.setForeground(new java.awt.Color(17, 17, 17));
        lblStep2.setText("2 · Productos");

        txtSearchProduct.setText("");
        txtSearchProduct.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtSearchProductActionPerformed(evt);
            }
        });

        btnSearchProduct.setText("Buscar");
        btnSearchProduct.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchProductActionPerformed(evt);
            }
        });

        tblProducts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Código", "Producto", "Stock", "Unidad", "Costo actual"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrProducts.setViewportView(tblProducts);

        lblQuantity.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblQuantity.setForeground(new java.awt.Color(82, 82, 82));
        lblQuantity.setText("Cantidad");

        txtQuantity.setFont(new java.awt.Font("JetBrains Mono", 0, 14)); // NOI18N
        txtQuantity.setText("");
        txtQuantity.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtQuantityActionPerformed(evt);
            }
        });

        lblUnitCost.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblUnitCost.setForeground(new java.awt.Color(82, 82, 82));
        lblUnitCost.setText("Costo unitario $");

        txtUnitCost.setFont(new java.awt.Font("JetBrains Mono", 0, 14)); // NOI18N
        txtUnitCost.setText("");
        txtUnitCost.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtUnitCostActionPerformed(evt);
            }
        });

        btnAdd.setBackground(new java.awt.Color(17, 17, 17));
        btnAdd.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnAdd.setForeground(new java.awt.Color(255, 255, 255));
        btnAdd.setText("Agregar a la compra");
        btnAdd.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddActionPerformed(evt);
            }
        });

        lblStep3.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblStep3.setForeground(new java.awt.Color(17, 17, 17));
        lblStep3.setText("3 · Detalle de la compra");

        tblDetail.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Código", "Producto", "Cantidad", "Unidad", "Costo unit.", "Subtotal"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrDetail.setViewportView(tblDetail);

        btnRemove.setText("Quitar producto");
        btnRemove.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveActionPerformed(evt);
            }
        });

        lblTotalTitle.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblTotalTitle.setForeground(new java.awt.Color(82, 82, 82));
        lblTotalTitle.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblTotalTitle.setText("Total de la compra");

        lblTotal.setFont(new java.awt.Font("JetBrains Mono", 1, 26)); // NOI18N
        lblTotal.setForeground(new java.awt.Color(17, 17, 17));
        lblTotal.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblTotal.setText("$ 0,00");

        pnlFooterLine.setBackground(new java.awt.Color(196, 196, 196));

        javax.swing.GroupLayout pnlFooterLineLayout = new javax.swing.GroupLayout(pnlFooterLine);
        pnlFooterLine.setLayout(pnlFooterLineLayout);
        pnlFooterLineLayout.setHorizontalGroup(
            pnlFooterLineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1120, Short.MAX_VALUE)
        );
        pnlFooterLineLayout.setVerticalGroup(
            pnlFooterLineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1, Short.MAX_VALUE)
        );

        btnCancel.setText("Cancelar");
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });

        btnConfirm.setBackground(new java.awt.Color(234, 88, 12));
        btnConfirm.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        btnConfirm.setForeground(new java.awt.Color(255, 255, 255));
        btnConfirm.setText("Confirmar compra");
        btnConfirm.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnConfirmActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 1120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 1120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblStep1, javax.swing.GroupLayout.PREFERRED_SIZE, 520, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(cmbSupplier, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 774, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(356, 356, 356)
                .addComponent(lblInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(356, 356, 356)
                .addComponent(txtInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSupplierInfo, javax.swing.GroupLayout.PREFERRED_SIZE, 520, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblStep2, javax.swing.GroupLayout.PREFERRED_SIZE, 520, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(txtSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 400, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 704, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(424, 424, 424)
                .addComponent(btnSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrProducts, javax.swing.GroupLayout.PREFERRED_SIZE, 520, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 984, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(txtQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 984, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(146, 146, 146)
                .addComponent(lblUnitCost, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 824, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(146, 146, 146)
                .addComponent(txtUnitCost, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 824, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(306, 306, 306)
                .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 230, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(556, 556, 556)
                .addComponent(lblStep3, javax.swing.GroupLayout.PREFERRED_SIZE, 548, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(556, 556, 556)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 548, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(556, 556, 556)
                .addComponent(btnRemove, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 394, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(860, 860, 860)
                .addComponent(lblTotalTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 244, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(760, 760, 760)
                .addComponent(lblTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 344, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlFooterLine, javax.swing.GroupLayout.PREFERRED_SIZE, 1120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(794, 794, 794)
                .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 186, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(944, 944, 944)
                .addComponent(btnConfirm, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 616, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(64, 64, 64)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 612, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(lblStep1, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 578, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(104, 104, 104)
                .addComponent(cmbSupplier, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 548, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(84, 84, 84)
                .addComponent(lblInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 578, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(104, 104, 104)
                .addComponent(txtInvoice, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 548, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(136, 136, 136)
                .addComponent(lblSupplierInfo, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 526, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(166, 166, 166)
                .addComponent(lblStep2, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 492, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(190, 190, 190)
                .addComponent(txtSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 462, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(190, 190, 190)
                .addComponent(btnSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 462, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(226, 226, 226)
                .addComponent(scrProducts, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 154, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(536, 536, 536)
                .addComponent(lblQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 126, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(556, 556, 556)
                .addComponent(txtQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 94, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(536, 536, 536)
                .addComponent(lblUnitCost, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 126, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(556, 556, 556)
                .addComponent(txtUnitCost, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 94, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(556, 556, 556)
                .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 94, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(lblStep3, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 578, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(104, 104, 104)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 422, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 154, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(536, 536, 536)
                .addComponent(btnRemove, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 114, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(534, 534, 534)
                .addComponent(lblTotalTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 128, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(552, 552, 552)
                .addComponent(lblTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 92, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(604, 604, 604)
                .addComponent(pnlFooterLine, javax.swing.GroupLayout.PREFERRED_SIZE, 1, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 75, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(620, 620, 620)
                .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 22, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(620, 620, 620)
                .addComponent(btnConfirm, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 22, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        cancelPurchase();
    }//GEN-LAST:event_formWindowClosing

    private void cmbSupplierActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbSupplierActionPerformed
        changeSupplier();
    }//GEN-LAST:event_cmbSupplierActionPerformed

    private void txtSearchProductActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchProductActionPerformed
        searchProducts();
    }//GEN-LAST:event_txtSearchProductActionPerformed

    private void btnSearchProductActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchProductActionPerformed
        searchProducts();
    }//GEN-LAST:event_btnSearchProductActionPerformed

    private void txtQuantityActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtQuantityActionPerformed
        txtUnitCost.requestFocusInWindow();
    }//GEN-LAST:event_txtQuantityActionPerformed

    private void txtUnitCostActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtUnitCostActionPerformed
        addProduct();
    }//GEN-LAST:event_txtUnitCostActionPerformed

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        addProduct();
    }//GEN-LAST:event_btnAddActionPerformed

    private void btnRemoveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveActionPerformed
        removeLine();
    }//GEN-LAST:event_btnRemoveActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        cancelPurchase();
    }//GEN-LAST:event_btnCancelActionPerformed

    private void btnConfirmActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnConfirmActionPerformed
        confirmPurchase();
    }//GEN-LAST:event_btnConfirmActionPerformed

    /**
     * Numbers in JetBrains Mono, to the right.
     */
    private static class NumberRenderer extends DefaultTableCellRenderer {

        private final int[] numberColumns;

        NumberRenderer(int[] numberColumns) {
            this.numberColumns = numberColumns;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            boolean number = ReportTable.contains(numberColumns, modelColumn);
            component.setFont(number || modelColumn == 0 ? SwingSupport.MONOSPACED_FONT : table.getFont());
            setHorizontalAlignment(number ? RIGHT : LEFT);
            if (!isSelected) {
                component.setBackground(Color.WHITE);
                component.setForeground(SwingSupport.INK);
            }
            return component;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnConfirm;
    private javax.swing.JButton btnRemove;
    private javax.swing.JButton btnSearchProduct;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.Supplier> cmbSupplier;
    private javax.swing.JLabel lblInvoice;
    private javax.swing.JLabel lblQuantity;
    private javax.swing.JLabel lblStep1;
    private javax.swing.JLabel lblStep2;
    private javax.swing.JLabel lblStep3;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblSupplierInfo;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotal;
    private javax.swing.JLabel lblTotalTitle;
    private javax.swing.JLabel lblUnitCost;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlFooterLine;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JScrollPane scrDetail;
    private javax.swing.JScrollPane scrProducts;
    private javax.swing.JTable tblDetail;
    private javax.swing.JTable tblProducts;
    private javax.swing.JTextField txtInvoice;
    private javax.swing.JTextField txtQuantity;
    private javax.swing.JTextField txtSearchProduct;
    private javax.swing.JTextField txtUnitCost;
    // End of variables declaration//GEN-END:variables
}
