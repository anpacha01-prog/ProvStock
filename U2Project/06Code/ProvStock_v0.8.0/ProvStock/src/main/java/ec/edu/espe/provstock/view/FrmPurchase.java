package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.PurchasingManager;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseDetail;
import ec.edu.espe.provstock.model.Supplier;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.math.BigDecimal;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * UC-15 Register purchase (includes UC-06 and UC-11): the products bought to a supplier
 * enter the stock when the purchase is confirmed (PURCHASE movements).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmPurchase extends JDialog {

    private final AppContext context;
    private final PurchasingManager purchasingManager;
    private Purchase purchase;

    private JComboBox<Supplier> cmbSupplier;
    private JTextField txtInvoice;
    private ProductPickerPanel pnlProducts;
    private JTextField txtQuantity;
    private JTextField txtUnitCost;
    private DefaultTableModel tblDetailModel;
    private JTable tblDetail;
    private JLabel lblTotal;

    public FrmPurchase(Frame owner, AppContext context) {
        super(owner, true);
        this.context = context;
        this.purchasingManager = context.getPurchasingManager();
        initComponents();
        refreshDetail();
    }

    private void initComponents() {
        setTitle("Registrar compra");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel pnlHeader = SwingSupport.createHeader("Registrar compra a proveedor",
                "Los productos comprados entran al stock al confirmar (purchase.json, purchaseDetail.json)");

        //---- supplier ----
        cmbSupplier = new JComboBox<>();
        for (Supplier supplier : purchasingManager.searchSuppliers("")) {
            cmbSupplier.addItem(supplier);
        }
        cmbSupplier.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                    boolean cellHasFocus) {
                String text = value instanceof Supplier supplier ? supplier.getName() + " (RUC " + supplier.getRuc() + ")"
                        : "";
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
        txtInvoice = new JTextField(14);
        JPanel pnlSupplier = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        pnlSupplier.setBorder(BorderFactory.createTitledBorder("1. Proveedor"));
        pnlSupplier.add(new JLabel("Proveedor activo:"));
        pnlSupplier.add(cmbSupplier);
        pnlSupplier.add(new JLabel("   Nº de factura (opcional):"));
        pnlSupplier.add(txtInvoice);

        //---- products ----
        pnlProducts = new ProductPickerPanel(context.getProductCatalog(), true);
        pnlProducts.getTable().getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting() && pnlProducts.getTable().getSelectedRow() >= 0) {
                txtUnitCost.setText(pnlProducts.getSelectedProduct().getPurchaseCost().toPlainString());
            }
        });
        txtQuantity = new JTextField("1", 5);
        txtUnitCost = new JTextField(6);
        JButton btnAdd = SwingSupport.createPrimaryButton("Agregar  >>");
        btnAdd.addActionListener(evt -> btnAddActionPerformed());
        JPanel pnlAdd = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        pnlAdd.add(new JLabel("Cantidad:"));
        pnlAdd.add(txtQuantity);
        pnlAdd.add(new JLabel("Costo unitario $:"));
        pnlAdd.add(txtUnitCost);
        pnlAdd.add(btnAdd);
        JPanel pnlSearch = new JPanel(new BorderLayout());
        pnlSearch.setBorder(BorderFactory.createTitledBorder("2. Productos"));
        pnlSearch.add(pnlProducts, BorderLayout.CENTER);
        pnlSearch.add(pnlAdd, BorderLayout.SOUTH);

        //---- detail ----
        tblDetailModel = SwingSupport.createTableModel("Código", "Producto", "Cantidad", "C. unitario", "Subtotal");
        tblDetail = SwingSupport.createTable(tblDetailModel);
        tblDetail.setAutoCreateRowSorter(false);
        SwingSupport.setColumnWidths(tblDetail, 70, 210, 60, 80, 80);
        SwingSupport.alignRight(tblDetail, 2, 3, 4);
        JButton btnRemove = SwingSupport.createDangerButton("Quitar producto");
        btnRemove.addActionListener(evt -> btnRemoveActionPerformed());
        lblTotal = new JLabel("TOTAL: $ 0.00", SwingConstants.RIGHT);
        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 20));
        lblTotal.setForeground(SwingSupport.SUCCESS);
        JPanel pnlDetailBottom = new JPanel(new BorderLayout());
        pnlDetailBottom.add(btnRemove, BorderLayout.WEST);
        pnlDetailBottom.add(lblTotal, BorderLayout.EAST);
        JPanel pnlDetail = new JPanel(new BorderLayout(0, 4));
        pnlDetail.setBorder(BorderFactory.createTitledBorder("3. Detalle de la compra"));
        pnlDetail.add(SwingSupport.scroll(tblDetail, 460, 200), BorderLayout.CENTER);
        pnlDetail.add(pnlDetailBottom, BorderLayout.SOUTH);

        JPanel pnlCenter = new JPanel(new GridLayout(1, 2, 10, 0));
        pnlCenter.add(pnlSearch);
        pnlCenter.add(pnlDetail);

        JPanel pnlBody = new JPanel(new BorderLayout(0, 8));
        pnlBody.setBorder(BorderFactory.createEmptyBorder(10, 10, 4, 10));
        pnlBody.add(pnlSupplier, BorderLayout.NORTH);
        pnlBody.add(pnlCenter, BorderLayout.CENTER);

        JButton btnCancel = SwingSupport.createButton("Cancelar compra");
        btnCancel.addActionListener(evt -> btnCancelActionPerformed());
        JButton btnConfirm = SwingSupport.createPrimaryButton("Confirmar compra");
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

    /**
     * The purchase is created with the first product, when the supplier is already chosen.
     */
    private Purchase currentPurchase() {
        Supplier supplier = SwingSupport.selected(cmbSupplier);
        if (supplier == null) {
            throw new IllegalArgumentException("Registre primero un proveedor activo.");
        }
        if (purchase == null) {
            purchase = new Purchase(supplier, context.getAccessManager().getCurrentUser(),
                    SwingSupport.optional(txtInvoice.getText()));
            cmbSupplier.setEnabled(false);
            txtInvoice.setEditable(false);
        }
        return purchase;
    }

    private void btnAddActionPerformed() {
        SwingSupport.runSafely(this, () -> {
            Product product = pnlProducts.getSelectedProduct();
            double quantity = SwingSupport.toDouble(txtQuantity.getText(), "Cantidad");
            BigDecimal unitCost = txtUnitCost.getText().isBlank() ? product.getPurchaseCost()
                    : SwingSupport.toMoney(txtUnitCost.getText(), "Costo unitario", true);
            currentPurchase().addProduct(product, quantity, unitCost);
            txtQuantity.setText("1");
        });
        refreshDetail();
    }

    private void btnRemoveActionPerformed() {
        int row = tblDetail.getSelectedRow();
        if (purchase == null || row < 0) {
            SwingSupport.showError(this, "Seleccione la línea que desea quitar.");
            return;
        }
        SwingSupport.runSafely(this, () -> purchase.removeProduct(purchase.getDetails().get(row).getProduct()));
        refreshDetail();
    }

    private void refreshDetail() {
        tblDetailModel.setRowCount(0);
        if (purchase == null) {
            lblTotal.setText("TOTAL: $ 0.00");
            return;
        }
        for (PurchaseDetail detail : purchase.getDetails()) {
            Product product = detail.getProduct();
            tblDetailModel.addRow(new Object[]{product.getCode(), product.getName(),
                SwingSupport.number(detail.getQuantity()) + " " + product.getUnitOfMeasure().getSymbol(),
                SwingSupport.money(detail.getUnitCost()), SwingSupport.money(detail.calculateSubtotal())});
        }
        lblTotal.setText("TOTAL: " + SwingSupport.money(purchase.calculateTotal()));
    }

    private void btnConfirmActionPerformed() {
        if (purchase == null || purchase.getDetails().isEmpty()) {
            SwingSupport.showError(this, "Agregue al menos un producto.");
            return;
        }
        if (!SwingSupport.confirm(this, "¿Confirmar la compra a " + purchase.getSupplier().getName() + " por "
                + SwingSupport.money(purchase.calculateTotal()) + "?")) {
            return;
        }
        if (!SwingSupport.runSafely(this, () -> purchasingManager.registerPurchase(purchase))) {
            return;
        }
        SwingSupport.saveData(this, context);
        SwingSupport.showInfo(this, "Compra Nº " + purchase.getNumber() + " registrada. El stock fue actualizado.");
        resetPurchase();
    }

    private void btnCancelActionPerformed() {
        if (purchase == null || SwingSupport.confirm(this, "¿Cancelar la compra actual?")) {
            resetPurchase();
        }
    }

    private void resetPurchase() {
        purchase = null;
        cmbSupplier.setEnabled(true);
        txtInvoice.setEditable(true);
        txtInvoice.setText("");
        txtUnitCost.setText("");
        pnlProducts.search();
        refreshDetail();
    }
}
