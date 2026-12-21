package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.CustomerManager;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.controller.SalesManager;
import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.PaymentMethod;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleDetail;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * UC-08 Register sale (JFrame Form): the business logic of ProvStock.
 * 1. Customer: Consumidor Final, a registered customer, or a new one (alternative flow 2a).
 * 2. Products: Sale checks the stock, the whole quantities of UNIT, ROLL and BOX (D5), and adds
 *    the quantities of the same product.
 * 3. Detail and totals: subtotal, VAT and total with BigDecimal, rounded HALF_UP (BR-06).
 * 4. Payment method and confirmation: SalesManager registers the sale, Inventory takes the
 *    products out of the stock (one stock movement per product) and warns about low stock.
 * The sale is saved in MongoDB (collections sale, saleDetail and stockMovement) and in the JSON
 * backup.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmSale extends javax.swing.JFrame {

    private final AppContext context;
    private final SalesManager salesManager;
    private final CustomerManager customerManager;
    private final ProductCatalog productCatalog;
    private final List<Product> shownProducts = new ArrayList<>();
    private Sale sale;

    /**
     * Creates new form FrmSale
     */
    public FrmSale(AppContext context) {
        this.context = context;
        this.salesManager = context.getSalesManager();
        this.customerManager = context.getCustomerManager();
        this.productCatalog = context.getProductCatalog();
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        prepareComponents();
        newSale();
        context.onRestore(this, this::showCurrentData);
    }

    /**
     * After a sale that could not be saved: the same customer and products are added again with
     * their current data. A product without enough stock is left out, and the message says it.
     */
    private void showCurrentData() {
        Sale previous = sale;
        String customerNumber = previous.getCustomer().getIdentificationNumber();
        sale = salesManager.createSale(customerManager.isRegistered(customerNumber)
                ? customerManager.findByIdentification(customerNumber) : customerManager.getFinalConsumer());
        StringBuilder leftOut = new StringBuilder();
        for (SaleDetail detail : previous.getDetails()) {
            String code = detail.getProduct().getCode();
            try {
                sale.addProduct(productCatalog.findByCode(code), detail.getQuantity());
            } catch (IllegalArgumentException | NoSuchElementException e) {
                leftOut.append("\n").append(code).append(": ").append(e.getMessage());
            }
        }
        showCustomer();
        refreshDetail();
        searchProducts();
        if (leftOut.length() > 0) {
            SwingSupport.showError(this, "Estos productos se quitaron del detalle:" + leftOut);
        }
    }

    /**
     * What the GUI Builder can not set: the payment methods, the behavior of the tables and the
     * fonts of the numbers.
     */
    private void prepareComponents() {
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        SwingSupport.fillCombo(cmbPaymentMethod, PaymentMethod.values(), null);
        for (JTable table : new JTable[]{tblProducts, tblDetail}) {
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setRowHeight(24);
            table.setFillsViewportHeight(true);
            table.getTableHeader().setReorderingAllowed(false);
            table.getTableHeader().setFont(SwingSupport.LABEL_FONT);
        }
        tblProducts.setAutoCreateRowSorter(true);
        //the lines of the detail are in the same order as the sale, so "Quitar línea" removes the right one
        tblDetail.setAutoCreateRowSorter(false);
        tblProducts.setDefaultRenderer(Object.class, new SaleTableRenderer(new int[]{0, 3, 4}, new int[]{3, 4}, 5));
        tblDetail.setDefaultRenderer(Object.class, new SaleTableRenderer(new int[]{1, 2, 3}, new int[]{1, 2, 3}, -1));
        SwingSupport.setColumnWidths(tblProducts, 90, 240, 60, 70, 80, 90);
        SwingSupport.setColumnWidths(tblDetail, 170, 80, 80, 90);
        tblProducts.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    addProduct();
                }
            }
        });
    }

    private void newSale() {
        //Enter with the field empty = "Consumidor Final", the same as in the console
        sale = salesManager.createSale(customerManager.getFinalConsumer());
        txtCustomerId.setText("");
        txtQuantity.setText("1");
        cmbPaymentMethod.setSelectedIndex(0);
        lblSaleNumber.setText(String.format("VENTA Nº %04d", salesManager.getNextSaleNumber()));
        lblVatTitle.setText("IVA " + TextFormat.percent(sale.getVatRate()));
        showCustomer();
        refreshDetail();
        searchProducts();
    }

    // =====================================================================
    // 1. Customer (alternative flow 2a: register a customer in the middle of the sale)
    // =====================================================================
    private void findCustomer() {
        String number = txtCustomerId.getText().trim();
        if (number.isEmpty()) {
            setCustomer(customerManager.getFinalConsumer());
            return;
        }
        if (customerManager.isRegistered(number)) {
            setCustomer(customerManager.findByIdentification(number));
            return;
        }
        if (SwingSupport.confirm(this, "El cliente " + number + " no está registrado.\n¿Desea registrarlo ahora?")) {
            openNewCustomer(number);
        }
    }

    private void openNewCustomer(String number) {
        new FrmNewCustomer(context, number, this).setVisible(true);
    }

    /**
     * Also called by FrmNewCustomer when the new customer is registered.
     */
    public void setCustomer(Customer customer) {
        SwingSupport.runSafely(this, () -> {
            if (!customer.isActive()) {
                throw new IllegalArgumentException("El cliente está inactivo.");
            }
            sale.setCustomer(customer);
            txtCustomerId.setText(customer.isFinalConsumer() ? "" : customer.getIdentificationNumber());
        });
        showCustomer();
    }

    private void showCustomer() {
        Customer customer = sale.getCustomer();
        lblCustomer.setText(customer.getName() + "  ·  " + customer.getIdentification());
    }

    // =====================================================================
    // 2. Products of the sale
    // =====================================================================
    private void searchProducts() {
        List<Product> found = productCatalog.search(txtSearchProduct.getText().trim(), null);
        SwingSupport.clearSelection(tblProducts);
        shownProducts.clear();
        shownProducts.addAll(found);
        DefaultTableModel model = (DefaultTableModel) tblProducts.getModel();
        model.setRowCount(0);
        for (Product product : found) {
            model.addRow(new Object[]{product.getCode(), product.getName(), product.getUnitOfMeasure().getSymbol(),
                SwingSupport.number(product.getCurrentStock()), SwingSupport.money(product.getSalePrice()),
                stockState(product)});
        }
    }

    /**
     * Available, low (at or below the minimum) or out of stock.
     */
    private static String stockState(Product product) {
        if (product.getCurrentStock() <= 0) {
            return "Agotado";
        }
        return product.isLowStock() ? "Bajo" : "Disponible";
    }

    private void addProduct() {
        SwingSupport.runSafely(this, () -> {
            int row = SwingSupport.selectedModelRow(tblProducts);
            if (row < 0) {
                throw new IllegalArgumentException("Seleccione un producto de la tabla.");
            }
            Product product = shownProducts.get(row);
            double quantity = SwingSupport.toDouble(txtQuantity.getText(), "Cantidad");
            //Sale checks the stock, whole quantities (D5) and adds the quantities of the same product
            sale.addProduct(product, quantity);
            txtQuantity.setText("1");
        });
        refreshDetail();
    }

    private void removeLine() {
        int row = tblDetail.getSelectedRow();
        if (row < 0) {
            SwingSupport.showError(this, "Seleccione la línea que desea quitar.");
            return;
        }
        SwingSupport.runSafely(this, () -> sale.removeProduct(sale.getDetails().get(row).getProduct()));
        refreshDetail();
    }

    // =====================================================================
    // 3. Detail and totals
    // =====================================================================
    private void refreshDetail() {
        DefaultTableModel model = (DefaultTableModel) tblDetail.getModel();
        model.setRowCount(0);
        for (SaleDetail detail : sale.getDetails()) {
            Product product = detail.getProduct();
            model.addRow(new Object[]{product.getName(),
                SwingSupport.number(detail.getQuantity()) + " " + product.getUnitOfMeasure().getSymbol(),
                SwingSupport.money(detail.getUnitPrice()), SwingSupport.money(detail.calculateSubtotal())});
        }
        sale.calculateTotal();
        lblSubtotal.setText(SwingSupport.money(sale.getSubtotal()));
        lblVat.setText(SwingSupport.money(sale.getVatAmount()));
        lblTotal.setText(SwingSupport.money(sale.getTotal()));
    }

    // =====================================================================
    // 4. Confirm / cancel
    // =====================================================================
    private void confirmSale() {
        if (sale.getDetails().isEmpty()) {
            SwingSupport.showError(this, "Agregue al menos un producto.");
            return;
        }
        sale.setPaymentMethod(SwingSupport.selected(cmbPaymentMethod));
        if (!SwingSupport.confirm(this, "¿Confirmar la venta a " + sale.getCustomer().getName() + " por "
                + SwingSupport.money(sale.getTotal()) + " (" + sale.getPaymentMethod().getLabel() + ")?")) {
            return;
        }
        //if there is an error the sale stays open, so the user can correct it
        Sale confirmed = sale;
        if (!SwingSupport.runAndSave(this, context, () -> salesManager.registerSale(confirmed))) {
            return;
        }
        StringBuilder message = new StringBuilder("Venta Nº " + sale.getNumber() + " registrada.\nTotal: "
                + SwingSupport.money(sale.getTotal()));
        for (Product product : context.getInventory().getLastAlerts()) {
            message.append("\n\nAviso: ").append(product.getName()).append(" quedó con stock bajo (")
                    .append(SwingSupport.number(product.getCurrentStock())).append("; mínimo ")
                    .append(SwingSupport.number(product.getMinimumStock())).append(").");
        }
        SwingSupport.showInfo(this, message.toString());
        newSale();
    }

    private void closeWindow() {
        if (sale.getDetails().isEmpty() || SwingSupport.confirm(this, "Hay una venta sin confirmar. ¿Cerrar la ventana?")) {
            dispose();
        }
    }

    private void cancelSale() {
        if (sale.getDetails().isEmpty() || SwingSupport.confirm(this, "¿Cancelar la venta actual?")) {
            newSale();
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
        lblSaleNumber = new javax.swing.JLabel();
        pnlAccent = new javax.swing.JPanel();
        lblCustomerTitle = new javax.swing.JLabel();
        lblCustomerId = new javax.swing.JLabel();
        txtCustomerId = new javax.swing.JTextField();
        btnFindCustomer = new javax.swing.JButton();
        btnNewCustomer = new javax.swing.JButton();
        lblCustomer = new javax.swing.JLabel();
        lblProductsTitle = new javax.swing.JLabel();
        lblSearchProduct = new javax.swing.JLabel();
        txtSearchProduct = new javax.swing.JTextField();
        btnSearchProduct = new javax.swing.JButton();
        lblQuantity = new javax.swing.JLabel();
        txtQuantity = new javax.swing.JTextField();
        btnAdd = new javax.swing.JButton();
        scrProducts = new javax.swing.JScrollPane();
        tblProducts = new javax.swing.JTable();
        lblProductsHint = new javax.swing.JLabel();
        lblDetailTitle = new javax.swing.JLabel();
        scrDetail = new javax.swing.JScrollPane();
        tblDetail = new javax.swing.JTable();
        btnRemove = new javax.swing.JButton();
        pnlTotals = new javax.swing.JPanel();
        lblSubtotalTitle = new javax.swing.JLabel();
        lblSubtotal = new javax.swing.JLabel();
        lblVatTitle = new javax.swing.JLabel();
        lblVat = new javax.swing.JLabel();
        pnlTotalLine = new javax.swing.JPanel();
        lblTotalTitle = new javax.swing.JLabel();
        lblTotal = new javax.swing.JLabel();
        lblPaymentMethod = new javax.swing.JLabel();
        cmbPaymentMethod = new javax.swing.JComboBox<>();
        btnCancel = new javax.swing.JButton();
        btnConfirm = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("Registrar venta");
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Registrar venta");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Cliente, productos, IVA y forma de pago");

        lblSaleNumber.setFont(new java.awt.Font("JetBrains Mono", 1, 15)); // NOI18N
        lblSaleNumber.setForeground(new java.awt.Color(234, 88, 12));
        lblSaleNumber.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblSaleNumber.setText("VENTA Nº 0001");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 500, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 600, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 700, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 400, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(800, 800, 800)
                .addComponent(lblSaleNumber, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 20, Short.MAX_VALUE))
        );
        pnlHeaderLayout.setVerticalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(6, 6, 6)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 24, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(36, 36, 36)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 6, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSaleNumber, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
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
            .addGap(0, 3, Short.MAX_VALUE)
        );

        lblCustomerTitle.setFont(new java.awt.Font("Space Grotesk", 1, 15)); // NOI18N
        lblCustomerTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblCustomerTitle.setText("1. Cliente");

        lblCustomerId.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblCustomerId.setForeground(new java.awt.Color(82, 82, 82));
        lblCustomerId.setText("Cédula / RUC (vacío = Consumidor Final)");

        txtCustomerId.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtCustomerId.setText("");
        txtCustomerId.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtCustomerIdActionPerformed(evt);
            }
        });

        btnFindCustomer.setText("Buscar");
        btnFindCustomer.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFindCustomerActionPerformed(evt);
            }
        });

        btnNewCustomer.setText("Nuevo cliente");
        btnNewCustomer.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewCustomerActionPerformed(evt);
            }
        });

        lblCustomer.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblCustomer.setForeground(new java.awt.Color(17, 17, 17));
        lblCustomer.setText("Consumidor Final");

        lblProductsTitle.setFont(new java.awt.Font("Space Grotesk", 1, 15)); // NOI18N
        lblProductsTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblProductsTitle.setText("2. Productos");

        lblSearchProduct.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblSearchProduct.setForeground(new java.awt.Color(82, 82, 82));
        lblSearchProduct.setText("Código, nombre o marca");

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

        lblQuantity.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblQuantity.setForeground(new java.awt.Color(82, 82, 82));
        lblQuantity.setText("Cantidad");

        txtQuantity.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtQuantity.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        txtQuantity.setText("1");
        txtQuantity.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtQuantityActionPerformed(evt);
            }
        });

        btnAdd.setBackground(new java.awt.Color(234, 88, 12));
        btnAdd.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnAdd.setForeground(new java.awt.Color(255, 255, 255));
        btnAdd.setText("Agregar");
        btnAdd.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddActionPerformed(evt);
            }
        });

        tblProducts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Código", "Producto", "Unidad", "Stock", "Precio", "Estado"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrProducts.setViewportView(tblProducts);

        lblProductsHint.setFont(new java.awt.Font("Inter", 0, 11)); // NOI18N
        lblProductsHint.setForeground(new java.awt.Color(82, 82, 82));
        lblProductsHint.setText("Doble clic en un producto también lo agrega a la venta.");

        lblDetailTitle.setFont(new java.awt.Font("Space Grotesk", 1, 15)); // NOI18N
        lblDetailTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblDetailTitle.setText("3. Detalle de la venta");

        tblDetail.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Producto", "Cantidad", "P. unit.", "Subtotal"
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

        btnRemove.setBackground(new java.awt.Color(255, 255, 255));
        btnRemove.setForeground(new java.awt.Color(185, 28, 28));
        btnRemove.setText("Quitar línea");
        btnRemove.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveActionPerformed(evt);
            }
        });

        pnlTotals.setBackground(new java.awt.Color(255, 255, 255));
        lblSubtotalTitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtotalTitle.setForeground(new java.awt.Color(82, 82, 82));
        lblSubtotalTitle.setText("Subtotal");

        lblSubtotal.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        lblSubtotal.setForeground(new java.awt.Color(17, 17, 17));
        lblSubtotal.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblSubtotal.setText("$ 0.00");

        lblVatTitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblVatTitle.setForeground(new java.awt.Color(82, 82, 82));
        lblVatTitle.setText("IVA 15 %");

        lblVat.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        lblVat.setForeground(new java.awt.Color(17, 17, 17));
        lblVat.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblVat.setText("$ 0.00");

        pnlTotalLine.setBackground(new java.awt.Color(196, 196, 196));

        javax.swing.GroupLayout pnlTotalLineLayout = new javax.swing.GroupLayout(pnlTotalLine);
        pnlTotalLine.setLayout(pnlTotalLineLayout);
        pnlTotalLineLayout.setHorizontalGroup(
            pnlTotalLineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 396, Short.MAX_VALUE)
        );
        pnlTotalLineLayout.setVerticalGroup(
            pnlTotalLineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1, Short.MAX_VALUE)
        );

        lblTotalTitle.setFont(new java.awt.Font("Space Grotesk", 1, 18)); // NOI18N
        lblTotalTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblTotalTitle.setText("Total");

        lblTotal.setFont(new java.awt.Font("JetBrains Mono", 1, 22)); // NOI18N
        lblTotal.setForeground(new java.awt.Color(17, 17, 17));
        lblTotal.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblTotal.setText("$ 0.00");


        javax.swing.GroupLayout pnlTotalsLayout = new javax.swing.GroupLayout(pnlTotals);
        pnlTotals.setLayout(pnlTotalsLayout);
        pnlTotalsLayout.setHorizontalGroup(
            pnlTotalsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSubtotalTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 212, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(212, 212, 212)
                .addComponent(lblSubtotal, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblVatTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 212, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(212, 212, 212)
                .addComponent(lblVat, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(pnlTotalLine, javax.swing.GroupLayout.PREFERRED_SIZE, 396, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTotalTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 212, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(192, 192, 192)
                .addComponent(lblTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
        );
        pnlTotalsLayout.setVerticalGroup(
            pnlTotalsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblSubtotalTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 92, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblSubtotal, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 92, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(38, 38, 38)
                .addComponent(lblVatTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 66, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(38, 38, 38)
                .addComponent(lblVat, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 66, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(68, 68, 68)
                .addComponent(pnlTotalLine, javax.swing.GroupLayout.PREFERRED_SIZE, 1, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 55, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblTotalTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
            .addGroup(pnlTotalsLayout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(lblTotal, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
        );

        lblPaymentMethod.setFont(new java.awt.Font("Space Grotesk", 1, 15)); // NOI18N
        lblPaymentMethod.setForeground(new java.awt.Color(17, 17, 17));
        lblPaymentMethod.setText("4. Forma de pago");


        btnCancel.setText("Cancelar venta");
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });

        btnConfirm.setBackground(new java.awt.Color(234, 88, 12));
        btnConfirm.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        btnConfirm.setForeground(new java.awt.Color(255, 255, 255));
        btnConfirm.setText("Confirmar venta");
        btnConfirm.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnConfirmActionPerformed(evt);
            }
        });

        btnClose.setText("Atrás");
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
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 1120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 1120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblCustomerTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 804, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblCustomerId, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 724, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(txtCustomerId, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 854, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(274, 274, 274)
                .addComponent(btnFindCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 96, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 750, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(378, 378, 378)
                .addComponent(btnNewCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 136, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 606, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 640, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 464, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblProductsTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 804, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 804, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(txtSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 804, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(324, 324, 324)
                .addComponent(btnSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 706, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(436, 436, 436)
                .addComponent(lblQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 84, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 600, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(436, 436, 436)
                .addComponent(txtQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 84, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 600, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(528, 528, 528)
                .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 128, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 464, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrProducts, javax.swing.GroupLayout.PREFERRED_SIZE, 640, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 464, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblProductsHint, javax.swing.GroupLayout.PREFERRED_SIZE, 640, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 464, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(676, 676, 676)
                .addComponent(lblDetailTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 144, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(676, 676, 676)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 428, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(676, 676, 676)
                .addComponent(btnRemove, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 304, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(676, 676, 676)
                .addComponent(pnlTotals, javax.swing.GroupLayout.PREFERRED_SIZE, 428, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(676, 676, 676)
                .addComponent(lblPaymentMethod, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 224, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(676, 676, 676)
                .addComponent(cmbPaymentMethod, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 244, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(676, 676, 676)
                .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 294, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(834, 834, 834)
                .addComponent(btnConfirm, javax.swing.GroupLayout.PREFERRED_SIZE, 270, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(556, 556, 556)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 464, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 620, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(60, 60, 60)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 3, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 617, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(lblCustomerTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 582, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(102, 102, 102)
                .addComponent(lblCustomerId, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 560, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(122, 122, 122)
                .addComponent(txtCustomerId, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 530, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(122, 122, 122)
                .addComponent(btnFindCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 530, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(122, 122, 122)
                .addComponent(btnNewCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 530, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(156, 156, 156)
                .addComponent(lblCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 502, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(190, 190, 190)
                .addComponent(lblProductsTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 468, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(216, 216, 216)
                .addComponent(lblSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 446, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(236, 236, 236)
                .addComponent(txtSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 416, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(236, 236, 236)
                .addComponent(btnSearchProduct, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 416, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(216, 216, 216)
                .addComponent(lblQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 446, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(236, 236, 236)
                .addComponent(txtQuantity, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 416, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(236, 236, 236)
                .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 416, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(274, 274, 274)
                .addComponent(scrProducts, javax.swing.GroupLayout.PREFERRED_SIZE, 352, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 54, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(632, 632, 632)
                .addComponent(lblProductsHint, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 30, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(lblDetailTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 582, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(102, 102, 102)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 270, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 308, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(380, 380, 380)
                .addComponent(btnRemove, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 272, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(418, 418, 418)
                .addComponent(pnlTotals, javax.swing.GroupLayout.PREFERRED_SIZE, 124, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 138, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(554, 554, 554)
                .addComponent(lblPaymentMethod, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 104, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(580, 580, 580)
                .addComponent(cmbPaymentMethod, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 72, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(626, 626, 626)
                .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 18, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(626, 626, 626)
                .addComponent(btnConfirm, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 18, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(634, 634, 634)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 18, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        closeWindow();
    }//GEN-LAST:event_formWindowClosing

    private void txtCustomerIdActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtCustomerIdActionPerformed
        findCustomer();
    }//GEN-LAST:event_txtCustomerIdActionPerformed

    private void btnFindCustomerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFindCustomerActionPerformed
        findCustomer();
    }//GEN-LAST:event_btnFindCustomerActionPerformed

    private void btnNewCustomerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewCustomerActionPerformed
        openNewCustomer(txtCustomerId.getText().trim());
    }//GEN-LAST:event_btnNewCustomerActionPerformed

    private void txtSearchProductActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchProductActionPerformed
        searchProducts();
    }//GEN-LAST:event_txtSearchProductActionPerformed

    private void btnSearchProductActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchProductActionPerformed
        searchProducts();
    }//GEN-LAST:event_btnSearchProductActionPerformed

    private void txtQuantityActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtQuantityActionPerformed
        addProduct();
    }//GEN-LAST:event_txtQuantityActionPerformed

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        addProduct();
    }//GEN-LAST:event_btnAddActionPerformed

    private void btnRemoveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveActionPerformed
        removeLine();
    }//GEN-LAST:event_btnRemoveActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        cancelSale();
    }//GEN-LAST:event_btnCancelActionPerformed

    private void btnConfirmActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnConfirmActionPerformed
        confirmSale();
    }//GEN-LAST:event_btnConfirmActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        closeWindow();
    }//GEN-LAST:event_btnCloseActionPerformed

    /**
     * Codes, quantities and prices in JetBrains Mono, numbers to the right, and the state of the
     * stock in color: green available, ocher low, red out of stock.
     */
    private static class SaleTableRenderer extends DefaultTableCellRenderer {

        private final int[] monoColumns;
        private final int[] rightColumns;
        private final int stateColumn;

        SaleTableRenderer(int[] monoColumns, int[] rightColumns, int stateColumn) {
            this.monoColumns = monoColumns;
            this.rightColumns = rightColumns;
            this.stateColumn = stateColumn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            label.setFont(contains(monoColumns, modelColumn) ? SwingSupport.MONOSPACED_FONT : table.getFont());
            label.setHorizontalAlignment(contains(rightColumns, modelColumn) ? SwingConstants.RIGHT : SwingConstants.LEFT);
            if (!isSelected) {
                label.setBackground(Color.WHITE);
                label.setForeground(SwingSupport.INK);
                if (modelColumn == stateColumn) {
                    label.setForeground(stateColor(String.valueOf(value)));
                    label.setFont(label.getFont().deriveFont(Font.BOLD));
                }
            }
            return label;
        }

        private static Color stateColor(String state) {
            switch (state) {
                case "Agotado":
                    return SwingSupport.DANGER;
                case "Bajo":
                    return SwingSupport.WARNING;
                default:
                    return SwingSupport.SUCCESS;
            }
        }

        private static boolean contains(int[] columns, int column) {
            for (int value : columns) {
                if (value == column) {
                    return true;
                }
            }
            return false;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnConfirm;
    private javax.swing.JButton btnFindCustomer;
    private javax.swing.JButton btnNewCustomer;
    private javax.swing.JButton btnRemove;
    private javax.swing.JButton btnSearchProduct;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.PaymentMethod> cmbPaymentMethod;
    private javax.swing.JLabel lblCustomer;
    private javax.swing.JLabel lblCustomerId;
    private javax.swing.JLabel lblCustomerTitle;
    private javax.swing.JLabel lblDetailTitle;
    private javax.swing.JLabel lblPaymentMethod;
    private javax.swing.JLabel lblProductsHint;
    private javax.swing.JLabel lblProductsTitle;
    private javax.swing.JLabel lblQuantity;
    private javax.swing.JLabel lblSaleNumber;
    private javax.swing.JLabel lblSearchProduct;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblSubtotal;
    private javax.swing.JLabel lblSubtotalTitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotal;
    private javax.swing.JLabel lblTotalTitle;
    private javax.swing.JLabel lblVat;
    private javax.swing.JLabel lblVatTitle;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlTotalLine;
    private javax.swing.JPanel pnlTotals;
    private javax.swing.JScrollPane scrDetail;
    private javax.swing.JScrollPane scrProducts;
    private javax.swing.JTable tblDetail;
    private javax.swing.JTable tblProducts;
    private javax.swing.JTextField txtCustomerId;
    private javax.swing.JTextField txtQuantity;
    private javax.swing.JTextField txtSearchProduct;
    // End of variables declaration//GEN-END:variables
}
