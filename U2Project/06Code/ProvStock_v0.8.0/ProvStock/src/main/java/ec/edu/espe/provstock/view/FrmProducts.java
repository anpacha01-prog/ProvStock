package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * UC-06 Search products and UC-07 Manage products: CRUD of Product.
 * Create (Guardar nuevo), Read all (tabla), Find (Buscar), Update (Actualizar),
 * Delete (Desactivar: the product stays in product.json with active = false, so the
 * old sales still find it).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmProducts extends JDialog {

    private final AppContext context;
    private final ProductCatalog productCatalog;
    private final AccessManager accessManager;
    private final boolean canManage;
    private final List<Product> shownProducts = new ArrayList<>();
    private Product selectedProduct;

    private JTextField txtSearch;
    private JComboBox<Category> cmbSearchCategory;
    private JCheckBox chkInactive;
    private DefaultTableModel tblProductsModel;
    private JTable tblProducts;

    private JTextField txtCode;
    private JTextField txtName;
    private JTextField txtDescription;
    private JComboBox<Category> cmbCategory;
    private JTextField txtBrand;
    private JComboBox<UnitOfMeasure> cmbUnit;
    private JTextField txtLocation;
    private JTextField txtPurchaseCost;
    private JTextField txtSalePrice;
    private JTextField txtMinimumStock;
    private JTextField txtInitialStock;
    private JLabel lblState;

    private JButton btnNew;
    private JButton btnSave;
    private JButton btnUpdate;
    private JButton btnDeactivate;

    public FrmProducts(Frame owner, AppContext context) {
        super(owner, true);
        this.context = context;
        this.productCatalog = context.getProductCatalog();
        this.accessManager = context.getAccessManager();
        this.canManage = accessManager.checkPermission(Role.MANAGE_PRODUCTS);
        initComponents();
        loadTable(productCatalog.getActiveProducts());
        clearForm();
    }

    private void initComponents() {
        setTitle(canManage ? "Gestionar productos" : "Buscar productos");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel pnlHeader = SwingSupport.createHeader(canManage ? "Gestión de productos" : "Búsqueda de productos",
                canManage ? "Registrar, buscar, actualizar y desactivar productos (product.json)"
                        : "Consulte código, stock, precio y ubicación en bodega");

        //---- search bar (Find / Read all) ----
        txtSearch = new JTextField(18);
        txtSearch.addActionListener(evt -> btnSearchActionPerformed());
        cmbSearchCategory = SwingSupport.createCombo(Category.values(), "Todas las categorías");
        chkInactive = new JCheckBox("Incluir inactivos");
        chkInactive.setVisible(canManage);
        JButton btnSearch = SwingSupport.createPrimaryButton("Buscar");
        btnSearch.addActionListener(evt -> btnSearchActionPerformed());
        JButton btnShowAll = SwingSupport.createButton("Mostrar todos");
        btnShowAll.addActionListener(evt -> btnShowAllActionPerformed());

        JPanel pnlSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlSearch.add(new JLabel("Código, nombre o marca:"));
        pnlSearch.add(txtSearch);
        pnlSearch.add(cmbSearchCategory);
        pnlSearch.add(chkInactive);
        pnlSearch.add(btnSearch);
        pnlSearch.add(btnShowAll);

        //---- table ----
        tblProductsModel = canManage
                ? SwingSupport.createTableModel("Código", "Nombre", "Categoría", "Stock", "Unidad", "Precio",
                        "Ubicación", "Margen %", "Estado")
                : SwingSupport.createTableModel("Código", "Nombre", "Categoría", "Stock", "Unidad", "Precio",
                        "Ubicación", "Estado");
        tblProducts = SwingSupport.createTable(tblProductsModel);
        tblProducts.setDefaultRenderer(Object.class, new LowStockRenderer());
        SwingSupport.setColumnWidths(tblProducts, 70, 210, 140, 60, 50, 70, 80, 70, 70);
        tblProducts.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                tblProductsSelectionChanged();
            }
        });

        JPanel pnlTable = new JPanel(new BorderLayout());
        pnlTable.add(pnlSearch, BorderLayout.NORTH);
        pnlTable.add(SwingSupport.scroll(tblProducts, 640, 380), BorderLayout.CENTER);
        JLabel lblLegend = new JLabel("  Filas en rojo: stock igual o menor al mínimo.");
        lblLegend.setForeground(SwingSupport.DANGER);
        pnlTable.add(lblLegend, BorderLayout.SOUTH);

        //---- form ----
        txtCode = new JTextField(14);
        txtName = new JTextField(14);
        txtDescription = new JTextField(14);
        cmbCategory = SwingSupport.createCombo(Category.values(), null);
        txtBrand = new JTextField(14);
        cmbUnit = SwingSupport.createCombo(UnitOfMeasure.values(), null);
        txtLocation = new JTextField(14);
        txtPurchaseCost = new JTextField(14);
        txtSalePrice = new JTextField(14);
        txtMinimumStock = new JTextField(14);
        txtInitialStock = new JTextField(14);
        lblState = new JLabel(" ");
        lblState.setFont(SwingSupport.LABEL_FONT);

        JPanel pnlForm = SwingSupport.createSection("Datos del producto");
        SwingSupport.addRow(pnlForm, 0, "Código:", txtCode);
        SwingSupport.addRow(pnlForm, 1, "Nombre:", txtName);
        SwingSupport.addRow(pnlForm, 2, "Descripción:", txtDescription);
        SwingSupport.addRow(pnlForm, 3, "Categoría:", cmbCategory);
        SwingSupport.addRow(pnlForm, 4, "Marca:", txtBrand);
        SwingSupport.addRow(pnlForm, 5, "Unidad:", cmbUnit);
        SwingSupport.addRow(pnlForm, 6, "Ubicación:", txtLocation);
        SwingSupport.addRow(pnlForm, 7, "Costo compra $:", txtPurchaseCost);
        SwingSupport.addRow(pnlForm, 8, "Precio venta $:", txtSalePrice);
        SwingSupport.addRow(pnlForm, 9, "Stock mínimo:", txtMinimumStock);
        SwingSupport.addRow(pnlForm, 10, "Stock (inicial):", txtInitialStock);
        SwingSupport.addRow(pnlForm, 11, "Estado:", lblState);
        SwingSupport.addFiller(pnlForm, 12);

        btnNew = SwingSupport.createButton("Nuevo");
        btnNew.addActionListener(evt -> clearForm());
        btnSave = SwingSupport.createPrimaryButton("Guardar nuevo");
        btnSave.addActionListener(evt -> btnSaveActionPerformed());
        btnUpdate = SwingSupport.createButton("Actualizar");
        btnUpdate.addActionListener(evt -> btnUpdateActionPerformed());
        btnDeactivate = SwingSupport.createDangerButton("Desactivar");
        btnDeactivate.addActionListener(evt -> btnDeactivateActionPerformed());

        JPanel pnlButtons = new JPanel(new java.awt.GridLayout(2, 2, 6, 6));
        pnlButtons.add(btnNew);
        pnlButtons.add(btnSave);
        pnlButtons.add(btnUpdate);
        pnlButtons.add(btnDeactivate);

        JPanel pnlRight = new JPanel(new BorderLayout(0, 8));
        pnlRight.add(pnlForm, BorderLayout.CENTER);
        pnlRight.add(pnlButtons, BorderLayout.SOUTH);
        pnlRight.setVisible(canManage);

        JPanel pnlBody = new JPanel(new BorderLayout(12, 0));
        pnlBody.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlBody.add(pnlTable, BorderLayout.CENTER);
        pnlBody.add(pnlRight, BorderLayout.EAST);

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
    // Read all / Find
    // =====================================================================
    private void btnSearchActionPerformed() {
        List<Product> found = productCatalog.search(txtSearch.getText().trim(),
                SwingSupport.selected(cmbSearchCategory));
        if (chkInactive.isSelected()) {
            found = filter(productCatalog.getAllProducts());
        }
        loadTable(found);
        if (found.isEmpty()) {
            SwingSupport.showInfo(this, "No se encontraron productos.");
        }
    }

    /**
     * With "Incluir inactivos" the search also looks at the deactivated products.
     */
    private List<Product> filter(List<Product> products) {
        String text = txtSearch.getText().trim().toLowerCase();
        Category category = SwingSupport.selected(cmbSearchCategory);
        List<Product> found = new ArrayList<>();
        for (Product product : products) {
            boolean matchesText = text.isEmpty() || product.getCode().toLowerCase().contains(text)
                    || product.getName().toLowerCase().contains(text)
                    || (product.getBrand() != null && product.getBrand().toLowerCase().contains(text));
            if (matchesText && (category == null || product.getCategory() == category)) {
                found.add(product);
            }
        }
        return found;
    }

    private void btnShowAllActionPerformed() {
        txtSearch.setText("");
        cmbSearchCategory.setSelectedIndex(0);
        loadTable(chkInactive.isSelected() ? productCatalog.getAllProducts() : productCatalog.getActiveProducts());
    }

    private void loadTable(List<Product> products) {
        shownProducts.clear();
        shownProducts.addAll(products);
        tblProductsModel.setRowCount(0);
        for (Product product : products) {
            List<Object> row = new ArrayList<>(List.of(product.getCode(), product.getName(),
                    product.getCategory().getLabel(), SwingSupport.number(product.getCurrentStock()),
                    product.getUnitOfMeasure().getSymbol(), SwingSupport.money(product.getSalePrice()),
                    TextFormat.location(product)));
            //RF03: the margin uses the purchase cost, so only the roles that manage products see it
            if (canManage) {
                row.add(product.getProfitMargin() + " %");
            }
            row.add(product.isActive() ? "Activo" : "Inactivo");
            tblProductsModel.addRow(row.toArray());
        }
    }

    private void tblProductsSelectionChanged() {
        int row = SwingSupport.selectedModelRow(tblProducts);
        if (row < 0 || !canManage) {
            return;
        }
        showProduct(shownProducts.get(row));
    }

    private void showProduct(Product product) {
        selectedProduct = product;
        txtCode.setText(product.getCode());
        txtCode.setEditable(false);
        txtName.setText(product.getName());
        txtDescription.setText(product.getDescription());
        cmbCategory.setSelectedItem(product.getCategory());
        txtBrand.setText(product.getBrand());
        cmbUnit.setSelectedItem(product.getUnitOfMeasure());
        txtLocation.setText(product.getLocation());
        txtPurchaseCost.setText(product.getPurchaseCost().toPlainString());
        txtSalePrice.setText(product.getSalePrice().toPlainString());
        txtMinimumStock.setText(SwingSupport.number(product.getMinimumStock()));
        //the stock only changes with sales, purchases or adjustments (FR-05.4)
        txtInitialStock.setText(SwingSupport.number(product.getCurrentStock()));
        txtInitialStock.setEditable(false);
        lblState.setText(product.isActive() ? "Activo" : "Inactivo");
        lblState.setForeground(product.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
        btnSave.setEnabled(false);
        btnUpdate.setEnabled(product.isActive());
        btnDeactivate.setEnabled(product.isActive());
    }

    private void clearForm() {
        selectedProduct = null;
        tblProducts.clearSelection();
        for (JTextField field : new JTextField[]{txtCode, txtName, txtDescription, txtBrand, txtLocation,
            txtPurchaseCost, txtSalePrice, txtMinimumStock, txtInitialStock}) {
            field.setText("");
        }
        txtCode.setEditable(true);
        txtInitialStock.setEditable(true);
        txtInitialStock.setText("0");
        cmbCategory.setSelectedIndex(0);
        cmbUnit.setSelectedIndex(0);
        lblState.setText("Nuevo producto");
        lblState.setForeground(SwingSupport.PRIMARY);
        btnSave.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDeactivate.setEnabled(false);
        txtCode.requestFocusInWindow();
    }

    // =====================================================================
    // Create
    // =====================================================================
    private void btnSaveActionPerformed() {
        Product[] created = new Product[1];
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            String code = SwingSupport.required(txtCode.getText(), "Código").toUpperCase();
            //BR-08: the code can not be repeated
            if (productCatalog.isRegistered(code)) {
                throw new IllegalArgumentException("Ya existe un producto con el código " + code + ".");
            }
            Product product = new Product(0, code, readProductInfo());
            UnitOfMeasure unit = product.getUnitOfMeasure();
            double initialStock = SwingSupport.toNonNegative(txtInitialStock.getText(), "Stock inicial");
            if (!unit.isValidQuantity(initialStock)) {
                throw new IllegalArgumentException("La unidad " + unit.getLabel() + " solo acepta cantidades enteras.");
            }
            //AS-05, FR-05.4: Inventory registers the product and loads the initial stock with an adjustment
            context.getInventory().registerProduct(product, initialStock, accessManager.getCurrentUser());
            created[0] = product;
        });
        if (done) {
            SwingSupport.showInfo(this, "Producto " + created[0].getCode() + " registrado con id " + created[0].getId()
                    + ".\nMargen de ganancia: " + created[0].getProfitMargin() + " %");
            btnShowAllActionPerformed();
            clearForm();
        }
    }

    private ProductInfo readProductInfo() {
        String name = SwingSupport.required(txtName.getText(), "Nombre");
        BigDecimal purchaseCost = SwingSupport.toMoney(txtPurchaseCost.getText(), "Costo de compra", true);
        BigDecimal salePrice = SwingSupport.toMoney(txtSalePrice.getText(), "Precio de venta", false);
        double minimumStock = SwingSupport.toNonNegative(txtMinimumStock.getText(), "Stock mínimo");
        return new ProductInfo(name, SwingSupport.selected(cmbCategory), SwingSupport.selected(cmbUnit))
                .withDescription(SwingSupport.optional(txtDescription.getText()))
                .withBrand(SwingSupport.optional(txtBrand.getText()))
                .withLocation(SwingSupport.optional(txtLocation.getText()))
                .withPrices(purchaseCost, salePrice)
                .withMinimumStock(minimumStock);
    }

    // =====================================================================
    // Update
    // =====================================================================
    private void btnUpdateActionPerformed() {
        if (selectedProduct == null) {
            SwingSupport.showError(this, "Seleccione un producto de la tabla.");
            return;
        }
        Product product = selectedProduct;
        boolean done = SwingSupport.runAndSave(this, context,
                () -> productCatalog.updateProduct(product, readProductInfo()));
        if (done) {
            SwingSupport.showInfo(this, "Producto actualizado. Margen de ganancia: " + product.getProfitMargin()
                    + " %.\n(El stock solo cambia con ventas, compras o ajustes.)");
            btnSearchActionPerformed();
            clearForm();
        }
    }

    // =====================================================================
    // Delete (deactivate)
    // =====================================================================
    private void btnDeactivateActionPerformed() {
        if (selectedProduct == null) {
            SwingSupport.showError(this, "Seleccione un producto de la tabla.");
            return;
        }
        Product product = selectedProduct;
        if (!SwingSupport.confirm(this, "¿Desactivar el producto " + product.getCode() + " - " + product.getName()
                + "?\nYa no se podrá vender, pero las ventas anteriores lo conservan.")) {
            return;
        }
        if (SwingSupport.runAndSave(this, context, () -> productCatalog.deactivateProduct(product))) {
            SwingSupport.showInfo(this, "Producto desactivado.");
            btnShowAllActionPerformed();
            clearForm();
        }
    }

    /**
     * Shows in red the products with low stock.
     */
    private class LowStockRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            Product product = shownProducts.get(table.convertRowIndexToModel(row));
            if (!isSelected) {
                component.setBackground(product.isLowStock() && product.isActive()
                        ? SwingSupport.LOW_STOCK_ROW : java.awt.Color.WHITE);
                component.setForeground(product.isActive() ? java.awt.Color.BLACK : java.awt.Color.GRAY);
            }
            return component;
        }
    }
}
