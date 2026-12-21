package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.Inventory;
import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.StockMovement;
import ec.edu.espe.provstock.utils.Formats;
import java.awt.Color;
import java.awt.Component;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * UC-12 View inventory and UC-13 Adjust stock (RF05), as a JFrame Form.
 * The table shows the stock of the active products (it is the sum of their movements, FR-03.3);
 * when a product is selected, its movements are shown (sales, purchases, voided sales and
 * adjustments, like a kardex). The owner and the warehouse clerk can adjust the stock with a
 * reason (permission ADJUST_STOCK); the salesperson only looks.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmInventory extends javax.swing.JFrame {

    private final AppContext context;
    private final Inventory inventory;
    private final boolean canAdjust;
    private final List<Product> shownProducts = new ArrayList<>();
    private Product selectedProduct;

    /**
     * Creates new form FrmInventory
     */
    public FrmInventory(AppContext context) {
        this.context = context;
        this.inventory = context.getInventory();
        context.getAccessManager().requirePermission(Role.VIEW_INVENTORY);
        this.canAdjust = context.getAccessManager().checkPermission(Role.ADJUST_STOCK);
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        prepareComponents();
        showAllProducts();
        context.onRestore(this, this::showCurrentData);
    }

    /**
     * After a change that could not be saved: the same product is selected again, with its
     * current stock, and the adjustment keeps what the user typed.
     */
    private void showCurrentData() {
        String code = selectedProduct == null ? null : selectedProduct.getCode();
        selectedProduct = code != null && context.getProductCatalog().isRegistered(code)
                ? context.getProductCatalog().findByCode(code) : null;
        loadTable(findProducts(txtSearch.getText().trim(), SwingSupport.selected(cmbCategory),
                chkLowStockOnly.isSelected()));
    }

    private void prepareComponents() {
        SwingSupport.fillCombo(cmbCategory, Category.values(), "Todas las categorías");
        prepareTable(tblInventory);
        tblInventory.setAutoCreateRowSorter(true);
        tblInventory.setDefaultRenderer(Object.class, new StockRenderer());
        SwingSupport.setColumnWidths(tblInventory, 70, 190, 120, 80, 60, 60, 50, 70, 70);
        tblInventory.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                int row = SwingSupport.selectedModelRow(tblInventory);
                showMovements(row < 0 ? null : shownProducts.get(row));
            }
        });
        prepareTable(tblMovements);
        tblMovements.setDefaultRenderer(Object.class, new MovementRenderer());
        SwingSupport.setColumnWidths(tblMovements, 116, 58, 58, 54, 74);
        pnlAdjust.setVisible(canAdjust);
        enableAdjust(false);
    }

    private static void prepareTable(JTable table) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
    }

    // =====================================================================
    // Stock of the products
    // =====================================================================
    private void searchProducts() {
        SwingSupport.runSafely(this, () -> loadTable(findProducts(txtSearch.getText().trim(),
                SwingSupport.selected(cmbCategory), chkLowStockOnly.isSelected())));
    }

    private void showAllProducts() {
        txtSearch.setText("");
        cmbCategory.setSelectedIndex(0);
        chkLowStockOnly.setSelected(false);
        loadTable(inventory.getStockOverview());
    }

    private List<Product> findProducts(String text, Category category, boolean lowStockOnly) {
        List<Product> found = new ArrayList<>();
        for (Product product : context.getProductCatalog().search(text, category)) {
            if (!lowStockOnly || product.isLowStock()) {
                found.add(product);
            }
        }
        return found;
    }

    private void loadTable(List<Product> products) {
        Product keep = selectedProduct;
        SwingSupport.clearSelection(tblInventory);
        shownProducts.clear();
        shownProducts.addAll(products);
        DefaultTableModel model = (DefaultTableModel) tblInventory.getModel();
        model.setRowCount(0);
        BigDecimal totalValue = BigDecimal.ZERO;
        int lowStock = 0;
        for (Product product : products) {
            model.addRow(new Object[]{product.getCode(), product.getName(), product.getCategory().getLabel(),
                TextFormat.location(product), SwingSupport.number(product.getCurrentStock()),
                SwingSupport.number(product.getMinimumStock()), product.getUnitOfMeasure().getSymbol(),
                SwingSupport.money(product.getStockValue()), stockState(product)});
            totalValue = totalValue.add(product.getStockValue());
            if (product.isLowStock()) {
                lowStock++;
            }
        }
        lblTotals.setText(products.size() + " productos  ·  " + lowStock + " con stock bajo  ·  valor del stock "
                + SwingSupport.money(totalValue));
        int row = shownProducts.indexOf(keep);
        if (row >= 0) {
            int viewRow = tblInventory.convertRowIndexToView(row);
            tblInventory.setRowSelectionInterval(viewRow, viewRow);
        } else {
            showMovements(null);
        }
    }

    private static String stockState(Product product) {
        if (product.getCurrentStock() <= 0) {
            return "Agotado";
        }
        return product.isLowStock() ? "Bajo" : "Disponible";
    }

    // =====================================================================
    // Movements of the selected product (kardex)
    // =====================================================================
    private void showMovements(Product product) {
        selectedProduct = product;
        DefaultTableModel model = (DefaultTableModel) tblMovements.getModel();
        model.setRowCount(0);
        if (product == null) {
            lblMovementsProduct.setText("Seleccione un producto de la tabla");
            enableAdjust(false);
            return;
        }
        List<StockMovement> movements = inventory.getMovementsByProduct(product);
        for (StockMovement movement : movements) {
            model.addRow(new Object[]{Formats.dateTime(movement.getDateTime()), movement.getType().getLabel(),
                String.format("%+.2f", movement.getQuantity()), movement.getUser().getUsername(), reference(movement)});
        }
        lblMovementsProduct.setText(product.getCode() + " · " + product.getName() + " · stock "
                + SwingSupport.number(product.getCurrentStock()) + " " + product.getUnitOfMeasure().getSymbol());
        enableAdjust(true);
    }

    /**
     * The sale or purchase that caused the movement, or the reason of an adjustment.
     */
    private static String reference(StockMovement movement) {
        if (movement.getSale() != null) {
            return "Venta Nº " + String.format("%04d", movement.getSale().getNumber());
        }
        if (movement.getPurchase() != null) {
            return "Compra Nº " + String.format("%04d", movement.getPurchase().getNumber());
        }
        return movement.getReason();
    }

    // =====================================================================
    // Adjust stock (UC-13)
    // =====================================================================
    private void enableAdjust(boolean enabled) {
        txtAdjustQuantity.setEnabled(enabled);
        txtAdjustReason.setEnabled(enabled);
        btnAdjust.setEnabled(enabled);
    }

    private void adjustStock() {
        if (selectedProduct == null) {
            SwingSupport.showError(this, "Seleccione un producto de la tabla.");
            return;
        }
        Product product = selectedProduct;
        double[] quantity = new double[1];
        if (!SwingSupport.runSafely(this, () -> {
            quantity[0] = SwingSupport.toDouble(txtAdjustQuantity.getText(), "Cantidad");
            SwingSupport.required(txtAdjustReason.getText(), "Motivo");
        })) {
            return;
        }
        if (!SwingSupport.confirm(this, String.format("¿%s %s %s a %s?%nStock actual: %s  →  nuevo stock: %s",
                quantity[0] > 0 ? "Sumar" : "Restar", SwingSupport.number(Math.abs(quantity[0])),
                product.getUnitOfMeasure().getSymbol(), product.getName(),
                SwingSupport.number(product.getCurrentStock()),
                SwingSupport.number(product.getCurrentStock() + quantity[0])))) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> inventory.adjustStock(product, quantity[0],
                txtAdjustReason.getText().trim(), context.getAccessManager().getCurrentUser()));
        if (done) {
            txtAdjustQuantity.setText("");
            txtAdjustReason.setText("");
            String alert = product.isLowStock() ? "\nAtención: el producto quedó con stock igual o menor al mínimo." : "";
            SwingSupport.showInfo(this, "Ajuste registrado. Nuevo stock: " + SwingSupport.number(
                    product.getCurrentStock()) + " " + product.getUnitOfMeasure().getSymbol() + "." + alert);
            searchProducts();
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

        pnlHeader = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        pnlAccent = new javax.swing.JPanel();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        cmbCategory = new javax.swing.JComboBox<>();
        chkLowStockOnly = new javax.swing.JCheckBox();
        btnSearch = new javax.swing.JButton();
        btnShowAll = new javax.swing.JButton();
        scrInventory = new javax.swing.JScrollPane();
        tblInventory = new javax.swing.JTable();
        lblTotals = new javax.swing.JLabel();
        lblLegend = new javax.swing.JLabel();
        lblMovementsTitle = new javax.swing.JLabel();
        lblMovementsProduct = new javax.swing.JLabel();
        scrMovements = new javax.swing.JScrollPane();
        tblMovements = new javax.swing.JTable();
        pnlAdjust = new javax.swing.JPanel();
        lblAdjustTitle = new javax.swing.JLabel();
        lblAdjustHint = new javax.swing.JLabel();
        lblAdjustQuantity = new javax.swing.JLabel();
        txtAdjustQuantity = new javax.swing.JTextField();
        lblAdjustReason = new javax.swing.JLabel();
        txtAdjustReason = new javax.swing.JTextField();
        btnAdjust = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Consultar inventario");

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Inventario");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Stock de cada producto, sus movimientos y ajustes manuales (RF05)");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1148, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1148, javax.swing.GroupLayout.PREFERRED_SIZE)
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
            .addGap(0, 1180, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 4, Short.MAX_VALUE)
        );

        lblSearch.setText("Código o nombre:");

        txtSearch.setText("");
        txtSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtSearchActionPerformed(evt);
            }
        });


        chkLowStockOnly.setText("Solo stock bajo");

        btnSearch.setBackground(new java.awt.Color(234, 88, 12));
        btnSearch.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setText("Buscar");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });

        btnShowAll.setText("Mostrar todos");
        btnShowAll.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnShowAllActionPerformed(evt);
            }
        });

        tblInventory.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Código", "Producto", "Categoría", "Ubicación", "Stock", "Mínimo", "Unidad", "Valor", "Estado"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrInventory.setViewportView(tblInventory);

        lblTotals.setFont(new java.awt.Font("JetBrains Mono", 0, 12)); // NOI18N
        lblTotals.setForeground(new java.awt.Color(17, 17, 17));
        lblTotals.setText(" ");

        lblLegend.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblLegend.setForeground(new java.awt.Color(82, 82, 82));
        lblLegend.setText("Filas en ocre: stock igual o menor al mínimo. Rojo: agotado.");

        lblMovementsTitle.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblMovementsTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblMovementsTitle.setText("Movimientos");

        lblMovementsProduct.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblMovementsProduct.setForeground(new java.awt.Color(82, 82, 82));
        lblMovementsProduct.setText("Seleccione un producto de la tabla");

        tblMovements.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Fecha", "Tipo", "Cantidad", "Usuario", "Referencia"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrMovements.setViewportView(tblMovements);

        pnlAdjust.setBackground(new java.awt.Color(255, 255, 255));
        lblAdjustTitle.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblAdjustTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblAdjustTitle.setText("Ajustar stock");

        lblAdjustHint.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblAdjustHint.setForeground(new java.awt.Color(82, 82, 82));
        lblAdjustHint.setText("Positivo suma, negativo resta (UC-13)");

        lblAdjustQuantity.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblAdjustQuantity.setText("Cantidad:");

        txtAdjustQuantity.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtAdjustQuantity.setText("");

        lblAdjustReason.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblAdjustReason.setText("Motivo:");

        txtAdjustReason.setText("");
        txtAdjustReason.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtAdjustReasonActionPerformed(evt);
            }
        });

        btnAdjust.setBackground(new java.awt.Color(234, 88, 12));
        btnAdjust.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnAdjust.setForeground(new java.awt.Color(255, 255, 255));
        btnAdjust.setText("Registrar ajuste");
        btnAdjust.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAdjustActionPerformed(evt);
            }
        });


        javax.swing.GroupLayout pnlAdjustLayout = new javax.swing.GroupLayout(pnlAdjust);
        pnlAdjust.setLayout(pnlAdjustLayout);
        pnlAdjustLayout.setHorizontalGroup(
            pnlAdjustLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblAdjustTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblAdjustHint, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblAdjustQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 256, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(110, 110, 110)
                .addComponent(txtAdjustQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 236, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblAdjustReason, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 256, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(110, 110, 110)
                .addComponent(txtAdjustReason, javax.swing.GroupLayout.PREFERRED_SIZE, 236, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(110, 110, 110)
                .addComponent(btnAdjust, javax.swing.GroupLayout.PREFERRED_SIZE, 236, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
        );
        pnlAdjustLayout.setVerticalGroup(
            pnlAdjustLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addComponent(lblAdjustTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 170, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(lblAdjustHint, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 152, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(58, 58, 58)
                .addComponent(lblAdjustQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 116, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(58, 58, 58)
                .addComponent(txtAdjustQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 116, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(92, 92, 92)
                .addComponent(lblAdjustReason, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 82, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(92, 92, 92)
                .addComponent(txtAdjustReason, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 82, Short.MAX_VALUE))
            .addGroup(pnlAdjustLayout.createSequentialGroup()
                .addGap(134, 134, 134)
                .addComponent(btnAdjust, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 34, Short.MAX_VALUE))
        );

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
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 1180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 1180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 1048, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(128, 128, 128)
                .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 902, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(284, 284, 284)
                .addComponent(cmbCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 726, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(460, 460, 460)
                .addComponent(chkLowStockOnly, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 590, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(594, 594, 594)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 506, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(680, 680, 680)
                .addComponent(btnShowAll, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 388, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrInventory, javax.swing.GroupLayout.PREFERRED_SIZE, 780, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 388, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblTotals, javax.swing.GroupLayout.PREFERRED_SIZE, 780, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 388, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblLegend, javax.swing.GroupLayout.PREFERRED_SIZE, 780, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 388, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(808, 808, 808)
                .addComponent(lblMovementsTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 360, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(808, 808, 808)
                .addComponent(lblMovementsProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 360, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(808, 808, 808)
                .addComponent(scrMovements, javax.swing.GroupLayout.PREFERRED_SIZE, 360, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(808, 808, 808)
                .addComponent(pnlAdjust, javax.swing.GroupLayout.PREFERRED_SIZE, 360, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1078, 1078, 1078)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 576, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(64, 64, 64)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 572, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(lblSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(cmbCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(chkLowStockOnly, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(btnShowAll, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(114, 114, 114)
                .addComponent(scrInventory, javax.swing.GroupLayout.PREFERRED_SIZE, 446, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 80, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(566, 566, 566)
                .addComponent(lblTotals, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 54, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(588, 588, 588)
                .addComponent(lblLegend, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 32, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(lblMovementsTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(104, 104, 104)
                .addComponent(lblMovementsProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 518, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(126, 126, 126)
                .addComponent(scrMovements, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 264, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(386, 386, 386)
                .addComponent(pnlAdjust, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 54, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(602, 602, 602)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 10, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        searchProducts();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        searchProducts();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAllActionPerformed
        showAllProducts();
    }//GEN-LAST:event_btnShowAllActionPerformed

    private void txtAdjustReasonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtAdjustReasonActionPerformed
        adjustStock();
    }//GEN-LAST:event_txtAdjustReasonActionPerformed

    private void btnAdjustActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAdjustActionPerformed
        adjustStock();
    }//GEN-LAST:event_btnAdjustActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    /**
     * Codes and numbers in JetBrains Mono; low stock in ocher rows and the state in color.
     */
    private class StockRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            boolean number = modelColumn == 4 || modelColumn == 5 || modelColumn == 7;
            component.setFont(number || modelColumn == 0 ? SwingSupport.MONOSPACED_FONT : table.getFont());
            setHorizontalAlignment(number ? RIGHT : LEFT);
            Product product = shownProducts.get(table.convertRowIndexToModel(row));
            if (!isSelected) {
                component.setBackground(product.isLowStock() ? SwingSupport.LOW_STOCK_ROW : Color.WHITE);
                component.setForeground(SwingSupport.INK);
                if (modelColumn == 8) {
                    component.setForeground(product.getCurrentStock() <= 0 ? SwingSupport.DANGER
                            : product.isLowStock() ? SwingSupport.WARNING : SwingSupport.SUCCESS);
                }
            }
            return component;
        }
    }

    /**
     * Entries in green and exits in red.
     */
    private class MovementRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            boolean quantity = table.convertColumnIndexToModel(column) == 2;
            component.setFont(quantity || column == 0 ? SwingSupport.MONOSPACED_FONT : table.getFont());
            setHorizontalAlignment(quantity ? RIGHT : LEFT);
            if (!isSelected) {
                component.setBackground(Color.WHITE);
                component.setForeground(!quantity ? SwingSupport.INK
                        : String.valueOf(value).startsWith("-") ? SwingSupport.DANGER : SwingSupport.SUCCESS);
            }
            return component;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdjust;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JCheckBox chkLowStockOnly;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.Category> cmbCategory;
    private javax.swing.JLabel lblAdjustHint;
    private javax.swing.JLabel lblAdjustQuantity;
    private javax.swing.JLabel lblAdjustReason;
    private javax.swing.JLabel lblAdjustTitle;
    private javax.swing.JLabel lblLegend;
    private javax.swing.JLabel lblMovementsProduct;
    private javax.swing.JLabel lblMovementsTitle;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotals;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlAdjust;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JScrollPane scrInventory;
    private javax.swing.JScrollPane scrMovements;
    private javax.swing.JTable tblInventory;
    private javax.swing.JTable tblMovements;
    private javax.swing.JTextField txtAdjustQuantity;
    private javax.swing.JTextField txtAdjustReason;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
