package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.Inventory;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.controller.StockMonitor;
import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.StockMovement;
import ec.edu.espe.provstock.utils.Formats;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * UC-12 View inventory, UC-13 Adjust stock and UC-18 Stock alerts. The stock is never
 * typed directly: an adjustment creates a StockMovement with its reason (N4).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmInventory extends JDialog {

    public static final int TAB_STOCK = 0;
    public static final int TAB_ALERTS = 1;

    private final AppContext context;
    private final Inventory inventory;
    private final ProductCatalog productCatalog;
    private final StockMonitor stockMonitor;
    private final List<Product> shownProducts = new ArrayList<>();

    private JTextField txtSearch;
    private JComboBox<Category> cmbCategory;
    private DefaultTableModel tblStockModel;
    private JTable tblStock;
    private DefaultTableModel tblMovementsModel;
    private JLabel lblMovements;
    private DefaultTableModel tblAlertsModel;
    private JLabel lblAlertsTotal;
    private JTabbedPane tabInventory;

    public FrmInventory(Frame owner, AppContext context, int tab) {
        super(owner, true);
        this.context = context;
        this.inventory = context.getInventory();
        this.productCatalog = context.getProductCatalog();
        this.stockMonitor = context.getStockMonitor();
        initComponents();
        loadStock(inventory.getStockOverview());
        loadAlerts();
        //the alerts are the last tab (the only one if the role can not view the inventory)
        if (tab == TAB_ALERTS) {
            tabInventory.setSelectedIndex(tabInventory.getTabCount() - 1);
        }
    }

    private void initComponents() {
        setTitle("Inventario");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel pnlHeader = SwingSupport.createHeader("Inventario",
                "Stock actual, movimientos (stockMovement.json), ajustes y alertas de stock mínimo");

        tabInventory = new JTabbedPane();
        if (context.getAccessManager().checkPermission(Role.VIEW_INVENTORY)) {
            tabInventory.addTab("Stock y movimientos", createStockTab());
        }
        if (context.getAccessManager().checkPermission(Role.RECEIVE_ALERTS)) {
            tabInventory.addTab("Alertas de stock (" + stockMonitor.countAlerts() + ")", createAlertsTab());
        }

        JPanel pnlBody = new JPanel(new BorderLayout());
        pnlBody.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));
        pnlBody.add(tabInventory, BorderLayout.CENTER);

        JButton btnClose = SwingSupport.createButton("Cerrar");
        btnClose.addActionListener(evt -> dispose());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlHeader, BorderLayout.NORTH);
        getContentPane().add(pnlBody, BorderLayout.CENTER);
        getContentPane().add(SwingSupport.createButtonBar(btnClose), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(getOwner());
    }

    // =====================================================================
    // UC-12 View inventory and UC-13 Adjust stock
    // =====================================================================
    private JPanel createStockTab() {
        txtSearch = new JTextField(16);
        txtSearch.addActionListener(evt -> btnFilterActionPerformed());
        cmbCategory = SwingSupport.createCombo(Category.values(), "Todas las categorías");
        JButton btnFilter = SwingSupport.createPrimaryButton("Filtrar");
        btnFilter.addActionListener(evt -> btnFilterActionPerformed());
        JButton btnAdjust = SwingSupport.createButton("Ajustar stock del seleccionado");
        btnAdjust.addActionListener(evt -> btnAdjustActionPerformed());
        btnAdjust.setVisible(context.getAccessManager().checkPermission(Role.ADJUST_STOCK));
        JPanel pnlFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        pnlFilters.add(new JLabel("Código o nombre:"));
        pnlFilters.add(txtSearch);
        pnlFilters.add(cmbCategory);
        pnlFilters.add(btnFilter);
        pnlFilters.add(btnAdjust);

        tblStockModel = SwingSupport.createTableModel("Código", "Producto", "Categoría", "Stock", "Mínimo",
                "Unidad", "Ubicación", "Valor en stock");
        tblStock = SwingSupport.createTable(tblStockModel);
        tblStock.setDefaultRenderer(Object.class, new LowStockRenderer());
        SwingSupport.setColumnWidths(tblStock, 70, 220, 190, 60, 60, 55, 80, 100);
        tblStock.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                showMovements();
            }
        });

        tblMovementsModel = SwingSupport.createTableModel("Id", "Fecha", "Tipo", "Cantidad", "Usuario", "Referencia");
        JTable tblMovements = SwingSupport.createTable(tblMovementsModel);
        SwingSupport.setColumnWidths(tblMovements, 40, 120, 110, 70, 90, 260);
        SwingSupport.alignRight(tblMovements, 3);
        lblMovements = new JLabel("Seleccione un producto para ver sus movimientos.");
        lblMovements.setFont(SwingSupport.LABEL_FONT);
        lblMovements.setForeground(SwingSupport.PRIMARY);

        JPanel pnlMovements = new JPanel(new BorderLayout(0, 4));
        pnlMovements.add(lblMovements, BorderLayout.NORTH);
        pnlMovements.add(SwingSupport.scroll(tblMovements, 800, 150), BorderLayout.CENTER);

        JPanel pnlTables = new JPanel(new GridLayout(2, 1, 0, 8));
        pnlTables.add(SwingSupport.scroll(tblStock, 900, 230));
        pnlTables.add(pnlMovements);

        JPanel pnlStock = new JPanel(new BorderLayout(0, 4));
        pnlStock.add(pnlFilters, BorderLayout.NORTH);
        pnlStock.add(pnlTables, BorderLayout.CENTER);
        JLabel lblLegend = new JLabel("  Filas en rojo: stock igual o menor al mínimo.");
        lblLegend.setForeground(SwingSupport.DANGER);
        pnlStock.add(lblLegend, BorderLayout.SOUTH);
        return pnlStock;
    }

    private void btnFilterActionPerformed() {
        String text = txtSearch.getText().trim();
        Category category = SwingSupport.selected(cmbCategory);
        loadStock(text.isEmpty() && category == null ? inventory.getStockOverview()
                : productCatalog.search(text, category));
    }

    private void loadStock(List<Product> products) {
        if (tblStockModel == null) {
            return;
        }
        shownProducts.clear();
        shownProducts.addAll(products);
        tblStockModel.setRowCount(0);
        for (Product product : products) {
            tblStockModel.addRow(new Object[]{product.getCode(), product.getName(), product.getCategory().getLabel(),
                SwingSupport.number(product.getCurrentStock()), SwingSupport.number(product.getMinimumStock()),
                product.getUnitOfMeasure().getSymbol(), TextFormat.location(product),
                SwingSupport.money(product.getStockValue())});
        }
        tblMovementsModel.setRowCount(0);
    }

    private Product selectedProduct() {
        int row = SwingSupport.selectedModelRow(tblStock);
        return row < 0 ? null : shownProducts.get(row);
    }

    private void showMovements() {
        Product product = selectedProduct();
        tblMovementsModel.setRowCount(0);
        if (product == null) {
            return;
        }
        for (StockMovement movement : inventory.getMovementsByProduct(product)) {
            tblMovementsModel.addRow(new Object[]{movement.getId(), Formats.dateTime(movement.getDateTime()),
                movement.getType().getLabel(), String.format("%+.2f", movement.getQuantity()),
                movement.getUser().getUsername(), reference(movement)});
        }
        lblMovements.setText("Movimientos de " + product.getName() + "   ·   Stock actual: "
                + SwingSupport.number(product.getCurrentStock()) + " " + product.getUnitOfMeasure().getSymbol());
    }

    private String reference(StockMovement movement) {
        if (movement.getSale() != null) {
            return "Venta Nº " + movement.getSale().getNumber();
        }
        if (movement.getPurchase() != null) {
            return "Compra Nº " + movement.getPurchase().getNumber();
        }
        return movement.getReason();
    }

    private void btnAdjustActionPerformed() {
        Product product = selectedProduct();
        if (product == null) {
            SwingSupport.showError(this, "Seleccione un producto de la tabla.");
            return;
        }
        JTextField txtQuantity = new JTextField(10);
        JTextField txtReason = new JTextField(20);
        JPanel pnlAdjust = new JPanel(new GridLayout(5, 1, 0, 4));
        pnlAdjust.add(new JLabel(product.getCode() + " - " + product.getName() + "   (stock actual: "
                + SwingSupport.number(product.getCurrentStock()) + ")"));
        pnlAdjust.add(new JLabel("Cantidad a ajustar (positiva suma, negativa resta):"));
        pnlAdjust.add(txtQuantity);
        pnlAdjust.add(new JLabel("Motivo del ajuste (por ejemplo: Conteo físico):"));
        pnlAdjust.add(txtReason);
        if (JOptionPane.showConfirmDialog(this, pnlAdjust, "Ajustar stock", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> inventory.adjustStock(product,
                SwingSupport.toDouble(txtQuantity.getText(), "Cantidad"),
                SwingSupport.required(txtReason.getText(), "Motivo"), context.getAccessManager().getCurrentUser()));
        if (done) {
            SwingSupport.showInfo(this, "Stock ajustado. Nuevo stock de " + product.getName() + ": "
                    + SwingSupport.number(product.getCurrentStock()));
            btnFilterActionPerformed();
            loadAlerts();
        }
    }

    // =====================================================================
    // UC-18 Stock alerts
    // =====================================================================
    private JPanel createAlertsTab() {
        tblAlertsModel = SwingSupport.createTableModel("Código", "Producto", "Stock", "Mínimo", "Unidad",
                "Ubicación", "Cantidad sugerida", "Costo estimado");
        JTable tblAlerts = SwingSupport.createTable(tblAlertsModel);
        SwingSupport.setColumnWidths(tblAlerts, 70, 240, 60, 60, 50, 80, 110, 100);
        SwingSupport.alignRight(tblAlerts, 2, 3, 6, 7);
        lblAlertsTotal = new JLabel(" ");
        lblAlertsTotal.setFont(SwingSupport.LABEL_FONT.deriveFont(14f));
        lblAlertsTotal.setForeground(SwingSupport.DANGER);
        JPanel pnlAlerts = new JPanel(new BorderLayout(0, 6));
        pnlAlerts.add(new JLabel("Productos con stock igual o menor al mínimo. Cantidad sugerida = 2 x mínimo - stock actual."),
                BorderLayout.NORTH);
        pnlAlerts.add(SwingSupport.scroll(tblAlerts, 800, 380), BorderLayout.CENTER);
        pnlAlerts.add(lblAlertsTotal, BorderLayout.SOUTH);
        return pnlAlerts;
    }

    private void loadAlerts() {
        if (tblAlertsModel == null) {
            return;
        }
        tblAlertsModel.setRowCount(0);
        for (Product product : stockMonitor.getLowStockProducts()) {
            tblAlertsModel.addRow(new Object[]{product.getCode(), product.getName(),
                SwingSupport.number(product.getCurrentStock()), SwingSupport.number(product.getMinimumStock()),
                product.getUnitOfMeasure().getSymbol(), TextFormat.location(product),
                SwingSupport.number(product.getSuggestedOrderQuantity()),
                SwingSupport.money(product.getEstimatedOrderCost())});
        }
        lblAlertsTotal.setText(stockMonitor.countAlerts() == 0
                ? "No hay alertas: todos los productos están sobre su stock mínimo."
                : "Costo estimado de todo el pedido sugerido: " + SwingSupport.money(stockMonitor.getTotalEstimatedOrderCost()));
    }

    private class LowStockRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            if (!isSelected) {
                Product product = shownProducts.get(table.convertRowIndexToModel(row));
                component.setBackground(product.isLowStock() ? SwingSupport.LOW_STOCK_ROW : Color.WHITE);
            }
            return component;
        }
    }
}
