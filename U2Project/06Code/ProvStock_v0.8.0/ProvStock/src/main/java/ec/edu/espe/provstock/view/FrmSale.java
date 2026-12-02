package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.CustomerManager;
import ec.edu.espe.provstock.controller.SalesManager;
import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.PaymentMethod;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleDetail;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * UC-08 Register sale (includes UC-06 Search products and UC-11 Update stock).
 * The stock, the VAT and the totals are calculated by the model (Sale) and the
 * controller (SalesManager), not by the window.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmSale extends JDialog {

    private final AppContext context;
    private final SalesManager salesManager;
    private final CustomerManager customerManager;
    private Sale sale;

    private JTextField txtCustomerId;
    private JLabel lblCustomer;
    private ProductPickerPanel pnlProducts;
    private JTextField txtQuantity;
    private DefaultTableModel tblDetailModel;
    private JTable tblDetail;
    private JComboBox<PaymentMethod> cmbPaymentMethod;
    private JLabel lblSubtotal;
    private JLabel lblVat;
    private JLabel lblTotal;

    public FrmSale(Frame owner, AppContext context) {
        super(owner, true);
        this.context = context;
        this.salesManager = context.getSalesManager();
        this.customerManager = context.getCustomerManager();
        initComponents();
        newSale();
    }

    private void initComponents() {
        setTitle("Registrar venta");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel pnlHeader = SwingSupport.createHeader("Registrar venta",
                "Vendedor: " + context.getAccessManager().getCurrentUser().getFullName());

        //---- customer ----
        txtCustomerId = new JTextField(14);
        txtCustomerId.addActionListener(evt -> btnFindCustomerActionPerformed());
        JButton btnFindCustomer = SwingSupport.createButton("Buscar cliente");
        btnFindCustomer.addActionListener(evt -> btnFindCustomerActionPerformed());
        JButton btnFinalConsumer = SwingSupport.createButton("Consumidor Final");
        btnFinalConsumer.addActionListener(evt -> setCustomer(customerManager.getFinalConsumer()));
        lblCustomer = new JLabel();
        lblCustomer.setFont(SwingSupport.LABEL_FONT);
        lblCustomer.setForeground(SwingSupport.PRIMARY);
        JPanel pnlCustomer = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        pnlCustomer.setBorder(BorderFactory.createTitledBorder("1. Cliente"));
        pnlCustomer.add(new JLabel("Cédula / RUC:"));
        pnlCustomer.add(txtCustomerId);
        pnlCustomer.add(btnFindCustomer);
        pnlCustomer.add(btnFinalConsumer);
        pnlCustomer.add(lblCustomer);

        //---- products ----
        pnlProducts = new ProductPickerPanel(context.getProductCatalog(), false);
        txtQuantity = new JTextField("1", 6);
        txtQuantity.addActionListener(evt -> btnAddActionPerformed());
        JButton btnAdd = SwingSupport.createPrimaryButton("Agregar a la venta  >>");
        btnAdd.addActionListener(evt -> btnAddActionPerformed());
        JPanel pnlAdd = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        pnlAdd.add(new JLabel("Cantidad:"));
        pnlAdd.add(txtQuantity);
        pnlAdd.add(btnAdd);
        JPanel pnlSearch = new JPanel(new BorderLayout());
        pnlSearch.setBorder(BorderFactory.createTitledBorder("2. Productos"));
        pnlSearch.add(pnlProducts, BorderLayout.CENTER);
        pnlSearch.add(pnlAdd, BorderLayout.SOUTH);

        //---- detail ----
        tblDetailModel = SwingSupport.createTableModel("Código", "Producto", "Cantidad", "P. unitario", "Subtotal");
        tblDetail = SwingSupport.createTable(tblDetailModel);
        tblDetail.setAutoCreateRowSorter(false);
        SwingSupport.setColumnWidths(tblDetail, 70, 210, 60, 80, 80);
        SwingSupport.alignRight(tblDetail, 2, 3, 4);
        JButton btnRemove = SwingSupport.createDangerButton("Quitar producto");
        btnRemove.addActionListener(evt -> btnRemoveActionPerformed());
        JPanel pnlDetail = new JPanel(new BorderLayout(0, 4));
        pnlDetail.setBorder(BorderFactory.createTitledBorder("3. Detalle de la venta"));
        pnlDetail.add(SwingSupport.scroll(tblDetail, 460, 170), BorderLayout.CENTER);
        JPanel pnlRemove = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlRemove.add(btnRemove);
        pnlDetail.add(pnlRemove, BorderLayout.SOUTH);

        //---- totals ----
        cmbPaymentMethod = SwingSupport.createCombo(PaymentMethod.values(), null);
        lblSubtotal = createAmountLabel(false);
        lblVat = createAmountLabel(false);
        lblTotal = createAmountLabel(true);
        JPanel pnlTotals = new JPanel(new GridLayout(4, 2, 8, 4));
        pnlTotals.setBorder(BorderFactory.createTitledBorder("4. Pago y totales"));
        pnlTotals.add(new JLabel("Forma de pago:"));
        pnlTotals.add(cmbPaymentMethod);
        pnlTotals.add(new JLabel("Subtotal:"));
        pnlTotals.add(lblSubtotal);
        pnlTotals.add(new JLabel("IVA " + TextFormat.percent(salesManager.getVatRate()) + ":"));
        pnlTotals.add(lblVat);
        JLabel lblTotalTitle = new JLabel("TOTAL:");
        lblTotalTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        pnlTotals.add(lblTotalTitle);
        pnlTotals.add(lblTotal);

        JPanel pnlRight = new JPanel(new BorderLayout(0, 8));
        pnlRight.add(pnlDetail, BorderLayout.CENTER);
        pnlRight.add(pnlTotals, BorderLayout.SOUTH);

        JPanel pnlCenter = new JPanel(new GridLayout(1, 2, 10, 0));
        pnlCenter.add(pnlSearch);
        pnlCenter.add(pnlRight);

        JPanel pnlBody = new JPanel(new BorderLayout(0, 8));
        pnlBody.setBorder(BorderFactory.createEmptyBorder(10, 10, 4, 10));
        pnlBody.add(pnlCustomer, BorderLayout.NORTH);
        pnlBody.add(pnlCenter, BorderLayout.CENTER);

        JButton btnCancel = SwingSupport.createButton("Cancelar venta");
        btnCancel.addActionListener(evt -> btnCancelActionPerformed());
        JButton btnConfirm = SwingSupport.createPrimaryButton("Confirmar venta");
        btnConfirm.addActionListener(evt -> btnConfirmActionPerformed());
        JButton btnClose = SwingSupport.createButton("Cerrar");
        btnClose.addActionListener(evt -> dispose());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlHeader, BorderLayout.NORTH);
        getContentPane().add(pnlBody, BorderLayout.CENTER);
        getContentPane().add(SwingSupport.createButtonBar(btnClose, btnCancel, btnConfirm), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(getOwner());
    }

    private JLabel createAmountLabel(boolean big) {
        JLabel label = new JLabel("$ 0.00", SwingConstants.RIGHT);
        label.setFont(new Font("SansSerif", Font.BOLD, big ? 20 : 13));
        label.setForeground(big ? SwingSupport.SUCCESS : SwingSupport.PRIMARY);
        return label;
    }

    private void newSale() {
        //Enter = "Consumidor Final", the same as in the console
        sale = salesManager.createSale(customerManager.getFinalConsumer());
        txtCustomerId.setText("");
        txtQuantity.setText("1");
        cmbPaymentMethod.setSelectedIndex(0);
        showCustomer();
        refreshDetail();
        pnlProducts.search();
    }

    // =====================================================================
    // Customer (alternative flow 2a: register a customer in the middle of the sale)
    // =====================================================================
    private void btnFindCustomerActionPerformed() {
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
            FrmCustomers frmCustomers = new FrmCustomers(this, context, number);
            frmCustomers.setVisible(true);
            if (frmCustomers.getRegisteredCustomer() != null) {
                setCustomer(frmCustomers.getRegisteredCustomer());
            }
        }
    }

    private void setCustomer(Customer customer) {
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
        lblCustomer.setText("  Cliente: " + customer.getName() + " (" + customer.getIdentification() + ")");
    }

    // =====================================================================
    // Products of the sale
    // =====================================================================
    private void btnAddActionPerformed() {
        SwingSupport.runSafely(this, () -> {
            Product product = pnlProducts.getSelectedProduct();
            double quantity = SwingSupport.toDouble(txtQuantity.getText(), "Cantidad");
            //Sale checks the stock, whole quantities (D5) and adds the quantities of the same product
            sale.addProduct(product, quantity);
            txtQuantity.setText("1");
        });
        refreshDetail();
    }

    private void btnRemoveActionPerformed() {
        int row = tblDetail.getSelectedRow();
        if (row < 0) {
            SwingSupport.showError(this, "Seleccione la línea que desea quitar.");
            return;
        }
        SwingSupport.runSafely(this, () -> sale.removeProduct(sale.getDetails().get(row).getProduct()));
        refreshDetail();
    }

    private void refreshDetail() {
        tblDetailModel.setRowCount(0);
        for (SaleDetail detail : sale.getDetails()) {
            Product product = detail.getProduct();
            tblDetailModel.addRow(new Object[]{product.getCode(), product.getName(),
                SwingSupport.number(detail.getQuantity()) + " " + product.getUnitOfMeasure().getSymbol(),
                SwingSupport.money(detail.getUnitPrice()), SwingSupport.money(detail.calculateSubtotal())});
        }
        sale.calculateTotal();
        lblSubtotal.setText(SwingSupport.money(sale.getSubtotal()));
        lblVat.setText(SwingSupport.money(sale.getVatAmount()));
        lblTotal.setText(SwingSupport.money(sale.getTotal()));
    }

    // =====================================================================
    // Confirm / cancel
    // =====================================================================
    private void btnConfirmActionPerformed() {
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
        if (!SwingSupport.runSafely(this, () -> salesManager.registerSale(sale))) {
            return;
        }
        SwingSupport.saveData(this, context);
        StringBuilder message = new StringBuilder("Venta Nº " + sale.getNumber() + " registrada correctamente.\nTotal: "
                + SwingSupport.money(sale.getTotal()));
        for (Product product : context.getInventory().getLastAlerts()) {
            message.append("\n\nAviso: ").append(product.getName()).append(" quedó con stock bajo (")
                    .append(SwingSupport.number(product.getCurrentStock())).append("; mínimo ")
                    .append(SwingSupport.number(product.getMinimumStock())).append(").");
        }
        SwingSupport.showInfo(this, message.toString());
        newSale();
    }

    private void btnCancelActionPerformed() {
        if (sale.getDetails().isEmpty() || SwingSupport.confirm(this, "¿Cancelar la venta actual?")) {
            newSale();
        }
    }
}
