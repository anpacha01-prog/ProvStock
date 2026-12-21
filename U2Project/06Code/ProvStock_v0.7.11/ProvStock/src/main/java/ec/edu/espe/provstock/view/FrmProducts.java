package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import ec.edu.espe.provstock.persistence.ProductRepository;
import java.awt.Color;
import java.awt.Component;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * UC-06 Search products and UC-07 Manage products: CRUD of Product (JFrame Form).
 * Create (Guardar nuevo), Read all (table and Mostrar todos), Find (Buscar), Update (Actualizar),
 * Delete (Desactivar: the product stays with active = false, so the old sales still find it).
 * With the database connected, every operation is done on the MongoDB collection "product"
 * with ProductRepository (insertOne, find, updateOne); without connection, only in memory and
 * in the JSON files.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmProducts extends javax.swing.JFrame {

    private static final int MARGIN_COLUMN = 7;

    private final AppContext context;
    private final ProductCatalog productCatalog;
    private final AccessManager accessManager;
    private final boolean canManage;
    //null if there is no connection to MongoDB Atlas
    private final ProductRepository productRepository;
    private final List<Product> shownProducts = new ArrayList<>();
    private Product selectedProduct;

    /**
     * Creates new form FrmProducts
     */
    public FrmProducts(AppContext context) {
        this.context = context;
        this.productCatalog = context.getProductCatalog();
        this.accessManager = context.getAccessManager();
        this.canManage = accessManager.checkPermission(Role.MANAGE_PRODUCTS);
        this.productRepository = context.getProductRepository();
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        prepareComponents();
        loadTable(findProducts("", null, false));
        clearForm();
        context.onRestore(this, this::showCurrentData);
    }

    /**
     * After a change that could not be saved: the table shows the current data (from memory, the
     * connection could have failed) and the form keeps what the user typed.
     */
    private void showCurrentData() {
        String code = selectedProduct == null ? null : selectedProduct.getCode();
        loadTable(chkInactive.isSelected() ? productCatalog.getAllProducts() : productCatalog.getActiveProducts());
        selectedProduct = code != null && productCatalog.isRegistered(code) ? productCatalog.findByCode(code) : null;
    }

    /**
     * What the GUI Builder can not set: the values of the combo boxes, the behavior of the
     * table, and the parts that depend on the role of the user.
     */
    private void prepareComponents() {
        SwingSupport.fillCombo(cmbSearchCategory, Category.values(), "Todas");
        SwingSupport.fillCombo(cmbCategory, Category.values(), null);
        SwingSupport.fillCombo(cmbUnit, UnitOfMeasure.values(), null);

        tblProducts.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblProducts.setRowHeight(24);
        tblProducts.setFillsViewportHeight(true);
        tblProducts.setAutoCreateRowSorter(true);
        tblProducts.getTableHeader().setReorderingAllowed(false);
        tblProducts.getTableHeader().setFont(SwingSupport.LABEL_FONT);
        tblProducts.setDefaultRenderer(Object.class, new LowStockRenderer());
        SwingSupport.setColumnWidths(tblProducts, 70, 210, 140, 60, 50, 70, 80, 70, 70);
        tblProducts.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                tblProductsSelectionChanged();
            }
        });

        if (!canManage) {
            //RF03: the margin uses the purchase cost, so only the roles that manage products see it
            tblProducts.removeColumn(tblProducts.getColumnModel().getColumn(MARGIN_COLUMN));
            setTitle("Buscar productos");
            lblTitle.setText("Búsqueda de productos");
            lblSubtitle.setText("Consulte código, stock, precio y ubicación en bodega");
            chkInactive.setVisible(false);
            for (JComponent component : formComponents()) {
                component.setVisible(false);
            }
        }
    }

    /**
     * The form on the right side: only the owner and the warehouse clerk use it.
     */
    private JComponent[] formComponents() {
        return new JComponent[]{lblProductData, lblCode, txtCode, lblName, txtName, lblDescription, txtDescription,
            lblCategory, cmbCategory, lblBrand, txtBrand, lblUnit, cmbUnit, lblLocation, txtLocation,
            lblPurchaseCost, txtPurchaseCost, lblSalePrice, txtSalePrice, lblMinimumStock, txtMinimumStock,
            lblInitialStock, txtInitialStock, lblStateTitle, lblState, btnNew, btnSave, btnUpdate, btnDeactivate,
            btnReactivate};
    }

    // =====================================================================
    // Read all / Find
    // =====================================================================
    private void searchProducts() {
        SwingSupport.runSafely(this, () -> {
            List<Product> found = findProducts(txtSearch.getText().trim(), SwingSupport.selected(cmbSearchCategory),
                    chkInactive.isSelected());
            loadTable(found);
            if (found.isEmpty()) {
                SwingSupport.showInfo(this, "No se encontraron productos.");
            }
        });
    }

    /**
     * Read all / Find. With the database, the search is a query (find) on the collection
     * "product"; the stock of each product found comes from its stock movements.
     */
    private List<Product> findProducts(String text, Category category, boolean includeInactive) {
        if (productRepository == null) {
            return includeInactive ? filter(productCatalog.getAllProducts(), text, category)
                    : productCatalog.search(text, category);
        }
        List<Product> found = new ArrayList<>();
        for (String code : productRepository.findCodes(text, category, includeInactive)) {
            if (productCatalog.isRegistered(code)) {
                found.add(productCatalog.findByCode(code));
            }
        }
        return found;
    }

    /**
     * Without the database, "Incluir inactivos" also looks at the deactivated products in memory.
     */
    private List<Product> filter(List<Product> products, String searchText, Category category) {
        String text = searchText.toLowerCase();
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

    private void showAllProducts() {
        txtSearch.setText("");
        cmbSearchCategory.setSelectedIndex(0);
        SwingSupport.runSafely(this, () -> loadTable(findProducts("", null, chkInactive.isSelected())));
    }

    private void loadTable(List<Product> products) {
        SwingSupport.clearSelection(tblProducts);
        shownProducts.clear();
        shownProducts.addAll(products);
        DefaultTableModel model = (DefaultTableModel) tblProducts.getModel();
        model.setRowCount(0);
        for (Product product : products) {
            model.addRow(new Object[]{product.getCode(), product.getName(), product.getCategory().getLabel(),
                SwingSupport.number(product.getCurrentStock()), product.getUnitOfMeasure().getSymbol(),
                SwingSupport.money(product.getSalePrice()), TextFormat.location(product),
                product.getProfitMargin() + " %", product.isActive() ? "Activo" : "Inactivo"});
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
        btnReactivate.setEnabled(!product.isActive());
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
        btnReactivate.setEnabled(false);
        txtCode.requestFocusInWindow();
    }

    // =====================================================================
    // Create
    // =====================================================================
    private void saveNewProduct() {
        ProductInfo info = readConfirmedInfo();
        if (info == null) {
            return;
        }
        Product[] created = new Product[1];
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            String code = SwingSupport.required(txtCode.getText(), "Código").toUpperCase();
            //BR-08: the code can not be repeated
            productCatalog.checkCodeIsFree(code);
            Product product = new Product(0, code, info);
            UnitOfMeasure unit = product.getUnitOfMeasure();
            double initialStock = SwingSupport.toNonNegative(txtInitialStock.getText(), "Stock inicial");
            if (!unit.isValidQuantity(initialStock)) {
                throw new IllegalArgumentException("La unidad " + unit.getLabel() + " solo acepta cantidades enteras.");
            }
            //AS-05, FR-05.4: Inventory registers the product and loads the initial stock with an adjustment
            context.getInventory().registerProduct(product, initialStock, accessManager.getCurrentUser());
            if (productRepository != null) {
                productRepository.insert(product);
            }
            created[0] = product;
        });
        if (done) {
            SwingSupport.showInfo(this, "Producto " + created[0].getCode() + " registrado con id " + created[0].getId()
                    + ".\nMargen de ganancia: " + created[0].getProfitMargin() + " %");
            showAllProducts();
            clearForm();
        }
    }

    /**
     * The data of the form. A sale price below the cost is allowed, but the user must confirm it.
     *
     * @return null if the data has an error or the user did not confirm
     */
    private ProductInfo readConfirmedInfo() {
        ProductInfo[] info = new ProductInfo[1];
        if (!SwingSupport.runSafely(this, () -> info[0] = readProductInfo())) {
            return null;
        }
        if (info[0].isBelowCost() && !SwingSupport.confirm(this, "El precio de venta ("
                + SwingSupport.money(info[0].getSalePrice()) + ") es menor que el costo de compra ("
                + SwingSupport.money(info[0].getPurchaseCost()) + ").\nCada unidad vendida dará pérdida. "
                + "¿Guardar de todos modos?")) {
            return null;
        }
        return info[0];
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
    private void updateProduct() {
        if (selectedProduct == null) {
            SwingSupport.showError(this, "Seleccione un producto de la tabla.");
            return;
        }
        Product product = selectedProduct;
        ProductInfo info = readConfirmedInfo();
        if (info == null) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            productCatalog.updateProduct(product, info);
            if (productRepository != null) {
                productRepository.update(product);
            }
        });
        if (done) {
            SwingSupport.showInfo(this, "Producto actualizado. Margen de ganancia: " + product.getProfitMargin()
                    + " %.\n(El stock solo cambia con ventas, compras o ajustes.)");
            searchProducts();
            clearForm();
        }
    }

    // =====================================================================
    // Delete (deactivate)
    // =====================================================================
    private void deactivateProduct() {
        if (selectedProduct == null) {
            SwingSupport.showError(this, "Seleccione un producto de la tabla.");
            return;
        }
        Product product = selectedProduct;
        if (!SwingSupport.confirm(this, "¿Desactivar el producto " + product.getCode() + " - " + product.getName()
                + "?\nYa no se podrá vender, pero las ventas anteriores lo conservan.")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            productCatalog.deactivateProduct(product);
            if (productRepository != null) {
                productRepository.deactivate(product);
            }
        });
        if (done) {
            SwingSupport.showInfo(this, "Producto desactivado.");
            showAllProducts();
            clearForm();
        }
    }

    private void reactivateProduct() {
        if (selectedProduct == null) {
            SwingSupport.showError(this, "Seleccione un producto de la tabla.");
            return;
        }
        Product product = selectedProduct;
        if (!SwingSupport.confirm(this, "¿Reactivar el producto " + product.getCode() + " - " + product.getName()
                + "?\nSe podrá vender y comprar otra vez.")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            productCatalog.reactivateProduct(product);
            if (productRepository != null) {
                productRepository.reactivate(product);
            }
        });
        if (done) {
            SwingSupport.showInfo(this, "Producto reactivado.");
            searchProducts();
            clearForm();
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
        cmbSearchCategory = new javax.swing.JComboBox<>();
        chkInactive = new javax.swing.JCheckBox();
        btnSearch = new javax.swing.JButton();
        btnShowAll = new javax.swing.JButton();
        scrProducts = new javax.swing.JScrollPane();
        tblProducts = new javax.swing.JTable();
        lblLegend = new javax.swing.JLabel();
        lblProductData = new javax.swing.JLabel();
        lblCode = new javax.swing.JLabel();
        txtCode = new javax.swing.JTextField();
        lblName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        lblDescription = new javax.swing.JLabel();
        txtDescription = new javax.swing.JTextField();
        lblCategory = new javax.swing.JLabel();
        cmbCategory = new javax.swing.JComboBox<>();
        lblBrand = new javax.swing.JLabel();
        txtBrand = new javax.swing.JTextField();
        lblUnit = new javax.swing.JLabel();
        cmbUnit = new javax.swing.JComboBox<>();
        lblLocation = new javax.swing.JLabel();
        txtLocation = new javax.swing.JTextField();
        lblPurchaseCost = new javax.swing.JLabel();
        txtPurchaseCost = new javax.swing.JTextField();
        lblSalePrice = new javax.swing.JLabel();
        txtSalePrice = new javax.swing.JTextField();
        lblMinimumStock = new javax.swing.JLabel();
        txtMinimumStock = new javax.swing.JTextField();
        lblInitialStock = new javax.swing.JLabel();
        txtInitialStock = new javax.swing.JTextField();
        lblStateTitle = new javax.swing.JLabel();
        lblState = new javax.swing.JLabel();
        btnNew = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnDeactivate = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        btnReactivate = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gestionar productos");

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Gestión de productos");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Registrar, buscar, actualizar, desactivar y reactivar productos (RF03)");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 600, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 564, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 900, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 264, Short.MAX_VALUE))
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
            .addGap(0, 1260, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 4, Short.MAX_VALUE)
        );

        lblSearch.setText("Código, nombre o marca:");

        txtSearch.setText("");
        txtSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtSearchActionPerformed(evt);
            }
        });


        chkInactive.setText("Incluir inactivos");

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

        tblProducts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Código", "Nombre", "Categoría", "Stock", "Unidad", "Precio", "Ubicación", "Margen %", "Estado"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrProducts.setViewportView(tblProducts);

        lblLegend.setForeground(new java.awt.Color(202, 138, 4));
        lblLegend.setText("Filas en ocre: stock igual o menor al mínimo.");

        lblProductData.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblProductData.setForeground(new java.awt.Color(17, 17, 17));
        lblProductData.setText("Datos del producto");

        lblCode.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblCode.setText("Código:");

        txtCode.setText("");

        lblName.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblName.setText("Nombre:");

        txtName.setText("");

        lblDescription.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblDescription.setText("Descripción:");

        txtDescription.setText("");

        lblCategory.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblCategory.setText("Categoría:");


        lblBrand.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblBrand.setText("Marca:");

        txtBrand.setText("");

        lblUnit.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblUnit.setText("Unidad:");


        lblLocation.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblLocation.setText("Ubicación:");

        txtLocation.setText("");

        lblPurchaseCost.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblPurchaseCost.setText("Costo compra $:");

        txtPurchaseCost.setText("");

        lblSalePrice.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblSalePrice.setText("Precio venta $:");

        txtSalePrice.setText("");

        lblMinimumStock.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblMinimumStock.setText("Stock mínimo:");

        txtMinimumStock.setText("");

        lblInitialStock.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblInitialStock.setText("Stock (inicial):");

        txtInitialStock.setText("");

        lblStateTitle.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblStateTitle.setText("Estado:");

        lblState.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblState.setForeground(new java.awt.Color(17, 17, 17));
        lblState.setText("Nuevo producto");

        btnNew.setText("Nuevo");
        btnNew.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(234, 88, 12));
        btnSave.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Guardar nuevo");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
            }
        });

        btnUpdate.setText("Actualizar");
        btnUpdate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateActionPerformed(evt);
            }
        });

        btnDeactivate.setBackground(new java.awt.Color(185, 28, 28));
        btnDeactivate.setForeground(new java.awt.Color(255, 255, 255));
        btnDeactivate.setText("Desactivar");
        btnDeactivate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeactivateActionPerformed(evt);
            }
        });

        btnClose.setText("Atrás");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnReactivate.setBackground(new java.awt.Color(21, 128, 61));
        btnReactivate.setForeground(new java.awt.Color(255, 255, 255));
        btnReactivate.setText("Reactivar");
        btnReactivate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReactivateActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 1260, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 1260, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 1103, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(160, 160, 160)
                .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 940, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(325, 325, 325)
                .addComponent(cmbSearchCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 775, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(490, 490, 490)
                .addComponent(chkInactive, javax.swing.GroupLayout.PREFERRED_SIZE, 122, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 648, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(615, 615, 615)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 565, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(700, 700, 700)
                .addComponent(btnShowAll, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 448, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrProducts, javax.swing.GroupLayout.PREFERRED_SIZE, 880, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 368, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblLegend, javax.swing.GroupLayout.PREFERRED_SIZE, 400, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 848, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblProductData, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 50, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblCode, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtCode, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(cmbCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblBrand, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtBrand, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(cmbUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblLocation, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtLocation, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblPurchaseCost, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtPurchaseCost, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblSalePrice, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtSalePrice, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblMinimumStock, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtMinimumStock, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblInitialStock, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(txtInitialStock, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(lblStateTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 238, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1025, 1025, 1025)
                .addComponent(lblState, javax.swing.GroupLayout.PREFERRED_SIZE, 223, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(btnNew, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 185, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1083, 1083, 1083)
                .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 185, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1083, 1083, 1083)
                .addComponent(btnDeactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(1158, 1158, 1158)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(910, 910, 910)
                .addComponent(btnReactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 185, Short.MAX_VALUE))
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
                .addComponent(cmbSearchCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(chkInactive, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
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
                .addComponent(scrProducts, javax.swing.GroupLayout.PREFERRED_SIZE, 440, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 86, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(560, 560, 560)
                .addComponent(lblLegend, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 60, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(lblProductData, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 534, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(114, 114, 114)
                .addComponent(lblCode, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 500, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(114, 114, 114)
                .addComponent(txtCode, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 500, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(148, 148, 148)
                .addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 466, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(148, 148, 148)
                .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 466, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(182, 182, 182)
                .addComponent(lblDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 432, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(182, 182, 182)
                .addComponent(txtDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 432, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(216, 216, 216)
                .addComponent(lblCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 398, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(216, 216, 216)
                .addComponent(cmbCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 398, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(250, 250, 250)
                .addComponent(lblBrand, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 364, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(250, 250, 250)
                .addComponent(txtBrand, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 364, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(284, 284, 284)
                .addComponent(lblUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 330, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(284, 284, 284)
                .addComponent(cmbUnit, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 330, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(318, 318, 318)
                .addComponent(lblLocation, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 296, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(318, 318, 318)
                .addComponent(txtLocation, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 296, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(352, 352, 352)
                .addComponent(lblPurchaseCost, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 262, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(352, 352, 352)
                .addComponent(txtPurchaseCost, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 262, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(386, 386, 386)
                .addComponent(lblSalePrice, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 228, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(386, 386, 386)
                .addComponent(txtSalePrice, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 228, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(420, 420, 420)
                .addComponent(lblMinimumStock, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 194, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(420, 420, 420)
                .addComponent(txtMinimumStock, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 194, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(454, 454, 454)
                .addComponent(lblInitialStock, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 160, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(454, 454, 454)
                .addComponent(txtInitialStock, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 160, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(488, 488, 488)
                .addComponent(lblStateTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 126, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(488, 488, 488)
                .addComponent(lblState, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 126, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(526, 526, 526)
                .addComponent(btnNew, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 84, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(526, 526, 526)
                .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 84, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(562, 562, 562)
                .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 48, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(562, 562, 562)
                .addComponent(btnDeactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 48, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(602, 602, 602)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 10, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(602, 602, 602)
                .addComponent(btnReactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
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

    private void btnNewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewActionPerformed
        clearForm();
    }//GEN-LAST:event_btnNewActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        saveNewProduct();
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        updateProduct();
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnDeactivateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeactivateActionPerformed
        deactivateProduct();
    }//GEN-LAST:event_btnDeactivateActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnReactivateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReactivateActionPerformed
        reactivateProduct();
    }//GEN-LAST:event_btnReactivateActionPerformed

    /**
     * Codes, stock, prices and margin in JetBrains Mono (numbers to the right); the products
     * with low stock in a light ocher row, and the inactive ones in gray.
     */
    private class LowStockRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            boolean mono = modelColumn == 0 || modelColumn == 3 || modelColumn == 5 || modelColumn == 7;
            component.setFont(mono ? SwingSupport.MONOSPACED_FONT : table.getFont());
            setHorizontalAlignment(modelColumn == 3 || modelColumn == 5 || modelColumn == 7 ? RIGHT : LEFT);
            Product product = shownProducts.get(table.convertRowIndexToModel(row));
            if (!isSelected) {
                component.setBackground(product.isLowStock() && product.isActive()
                        ? SwingSupport.LOW_STOCK_ROW : Color.WHITE);
                component.setForeground(product.isActive() ? SwingSupport.INK : SwingSupport.LINE);
                if (modelColumn == 8) {
                    component.setForeground(product.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
                }
            }
            return component;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnDeactivate;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnReactivate;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnShowAll;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JCheckBox chkInactive;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.Category> cmbCategory;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.Category> cmbSearchCategory;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.UnitOfMeasure> cmbUnit;
    private javax.swing.JLabel lblBrand;
    private javax.swing.JLabel lblCategory;
    private javax.swing.JLabel lblCode;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblInitialStock;
    private javax.swing.JLabel lblLegend;
    private javax.swing.JLabel lblLocation;
    private javax.swing.JLabel lblMinimumStock;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblProductData;
    private javax.swing.JLabel lblPurchaseCost;
    private javax.swing.JLabel lblSalePrice;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblState;
    private javax.swing.JLabel lblStateTitle;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUnit;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JScrollPane scrProducts;
    private javax.swing.JTable tblProducts;
    private javax.swing.JTextField txtBrand;
    private javax.swing.JTextField txtCode;
    private javax.swing.JTextField txtDescription;
    private javax.swing.JTextField txtInitialStock;
    private javax.swing.JTextField txtLocation;
    private javax.swing.JTextField txtMinimumStock;
    private javax.swing.JTextField txtName;
    private javax.swing.JTextField txtPurchaseCost;
    private javax.swing.JTextField txtSalePrice;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
