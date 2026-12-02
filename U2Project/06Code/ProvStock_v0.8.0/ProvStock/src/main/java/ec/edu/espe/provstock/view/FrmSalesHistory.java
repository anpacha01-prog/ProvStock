package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.SalesManager;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleDetail;
import ec.edu.espe.provstock.model.SaleFilter;
import ec.edu.espe.provstock.model.SaleStatus;
import ec.edu.espe.provstock.model.SalesSummary;
import ec.edu.espe.provstock.model.User;
import ec.edu.espe.provstock.utils.Formats;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * UC-16 View sales history and UC-09 Void sale. The owner sees all the sales with filters;
 * a salesperson only sees the sales of today that he or she can void (OI-06).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmSalesHistory extends JDialog {

    private final AppContext context;
    private final SalesManager salesManager;
    private final boolean canViewHistory;
    private final List<Sale> shownSales = new ArrayList<>();

    private JTextField txtFrom;
    private JTextField txtTo;
    private JComboBox<Object> cmbSalesperson;
    private JTextField txtCustomerId;
    private JComboBox<SaleStatus> cmbStatus;
    private DefaultTableModel tblSalesModel;
    private JTable tblSales;
    private JLabel lblSummary;
    private JTextArea txaDetail;
    private JButton btnVoid;

    public FrmSalesHistory(Frame owner, AppContext context) {
        super(owner, true);
        this.context = context;
        this.salesManager = context.getSalesManager();
        this.canViewHistory = context.getAccessManager().checkPermission(Role.VIEW_SALES_HISTORY);
        initComponents();
        if (canViewHistory) {
            loadTable(salesManager.getAllSales());
        } else {
            loadTable(salesManager.getVoidableSales());
        }
    }

    private void initComponents() {
        setTitle(canViewHistory ? "Historial de ventas" : "Anular venta");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel pnlHeader = SwingSupport.createHeader(canViewHistory ? "Historial de ventas" : "Anular venta",
                canViewHistory ? "Filtre las ventas, vea su detalle y anúlelas (sale.json, saleDetail.json)"
                        : "Sus ventas de hoy que todavía puede anular");

        //---- filters ----
        txtFrom = new JTextField(8);
        txtTo = new JTextField(8);
        cmbSalesperson = new JComboBox<>();
        cmbSalesperson.addItem("Todos");
        for (User user : context.getAccessManager().getUsers()) {
            cmbSalesperson.addItem(user.getUsername());
        }
        txtCustomerId = new JTextField(11);
        cmbStatus = SwingSupport.createCombo(SaleStatus.values(), "Todos");
        JButton btnFilter = SwingSupport.createPrimaryButton("Filtrar");
        btnFilter.addActionListener(evt -> btnFilterActionPerformed());
        JButton btnClear = SwingSupport.createButton("Limpiar");
        btnClear.addActionListener(evt -> {
            txtFrom.setText("");
            txtTo.setText("");
            cmbSalesperson.setSelectedIndex(0);
            txtCustomerId.setText("");
            cmbStatus.setSelectedIndex(0);
            loadTable(salesManager.getAllSales());
        });
        JPanel pnlFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        pnlFilters.setBorder(BorderFactory.createTitledBorder("Filtros (fechas dd/mm/aaaa, vacío = sin filtro)"));
        pnlFilters.add(new JLabel("Desde:"));
        pnlFilters.add(txtFrom);
        pnlFilters.add(new JLabel("Hasta:"));
        pnlFilters.add(txtTo);
        pnlFilters.add(new JLabel("Vendedor:"));
        pnlFilters.add(cmbSalesperson);
        pnlFilters.add(new JLabel("Cliente:"));
        pnlFilters.add(txtCustomerId);
        pnlFilters.add(new JLabel("Estado:"));
        pnlFilters.add(cmbStatus);
        pnlFilters.add(btnFilter);
        pnlFilters.add(btnClear);
        pnlFilters.setVisible(canViewHistory);

        //---- table ----
        tblSalesModel = SwingSupport.createTableModel("Nº", "Fecha", "Cliente", "Vendedor", "Pago", "Estado", "Total");
        tblSales = SwingSupport.createTable(tblSalesModel);
        SwingSupport.setColumnWidths(tblSales, 40, 120, 200, 90, 100, 80, 80);
        SwingSupport.alignRight(tblSales, 6);
        tblSales.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                tblSalesSelectionChanged();
            }
        });
        lblSummary = new JLabel(" ");
        lblSummary.setFont(SwingSupport.LABEL_FONT);
        lblSummary.setForeground(SwingSupport.PRIMARY);

        JPanel pnlTable = new JPanel(new BorderLayout(0, 4));
        pnlTable.add(SwingSupport.scroll(tblSales, 640, 340), BorderLayout.CENTER);
        pnlTable.add(lblSummary, BorderLayout.SOUTH);

        //---- detail ----
        txaDetail = new JTextArea(18, 40);
        txaDetail.setEditable(false);
        txaDetail.setFont(SwingSupport.MONOSPACED_FONT);
        btnVoid = SwingSupport.createDangerButton("Anular venta seleccionada");
        btnVoid.setEnabled(false);
        btnVoid.addActionListener(evt -> btnVoidActionPerformed());
        JPanel pnlDetail = new JPanel(new BorderLayout(0, 6));
        pnlDetail.setBorder(BorderFactory.createTitledBorder("Detalle de la venta"));
        pnlDetail.add(SwingSupport.scroll(txaDetail, 380, 340), BorderLayout.CENTER);
        pnlDetail.add(btnVoid, BorderLayout.SOUTH);

        JPanel pnlCenter = new JPanel(new BorderLayout(10, 0));
        pnlCenter.add(pnlTable, BorderLayout.CENTER);
        pnlCenter.add(pnlDetail, BorderLayout.EAST);

        JPanel pnlBody = new JPanel(new BorderLayout(0, 8));
        pnlBody.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));
        pnlBody.add(pnlFilters, BorderLayout.NORTH);
        pnlBody.add(pnlCenter, BorderLayout.CENTER);

        JButton btnClose = SwingSupport.createButton("Cerrar");
        btnClose.addActionListener(evt -> dispose());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlHeader, BorderLayout.NORTH);
        getContentPane().add(pnlBody, BorderLayout.CENTER);
        getContentPane().add(SwingSupport.createButtonBar(btnClose), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(getOwner());
    }

    private void btnFilterActionPerformed() {
        SwingSupport.runSafely(this, () -> {
            SaleFilter filter = new SaleFilter().from(SwingSupport.toOptionalDate(txtFrom.getText(), "Desde"))
                    .to(SwingSupport.toOptionalDate(txtTo.getText(), "Hasta"));
            if (cmbSalesperson.getSelectedIndex() > 0) {
                filter.bySalesperson(context.getAccessManager().findUser((String) cmbSalesperson.getSelectedItem()));
            }
            String identification = txtCustomerId.getText().trim();
            if (!identification.isEmpty()) {
                filter.byCustomer(context.getCustomerManager().findByIdentification(identification));
            }
            filter.withStatus(SwingSupport.selected(cmbStatus));
            loadTable(salesManager.filterSales(filter));
        });
    }

    private void loadTable(List<Sale> sales) {
        shownSales.clear();
        shownSales.addAll(sales);
        tblSalesModel.setRowCount(0);
        for (Sale sale : sales) {
            tblSalesModel.addRow(new Object[]{sale.getNumber(), Formats.dateTime(sale.getDateTime()),
                sale.getCustomer().getName(), sale.getRegisteredBy().getUsername(), sale.getPaymentMethod().getLabel(),
                sale.getStatus().getLabel(), SwingSupport.money(sale.getTotal())});
        }
        txaDetail.setText(sales.isEmpty() ? "No hay ventas para mostrar." : "Seleccione una venta de la tabla.");
        btnVoid.setEnabled(false);
        //RF07: totals of the listed sales; the voided sales are counted apart and not added
        SalesSummary summary = salesManager.summarize(sales);
        lblSummary.setText(String.format("Ventas: %d   (anuladas, no sumadas: %d)   Subtotal: %s   IVA: %s   "
                + "Total: %s", summary.getSalesCount(), summary.getVoidedCount(), SwingSupport.money(summary.getSubtotal()),
                SwingSupport.money(summary.getVatAmount()), SwingSupport.money(summary.getTotal())));
    }

    private void tblSalesSelectionChanged() {
        int row = SwingSupport.selectedModelRow(tblSales);
        if (row < 0) {
            return;
        }
        Sale sale = shownSales.get(row);
        txaDetail.setText(formatSale(sale));
        txaDetail.setCaretPosition(0);
        btnVoid.setEnabled(!sale.isVoided() && salesManager.canVoid(sale));
    }

    private String formatSale(Sale sale) {
        StringBuilder text = new StringBuilder();
        text.append("VENTA Nº ").append(sale.getNumber()).append("   ").append(sale.getStatus().getLabel().toUpperCase())
                .append("\nFecha:    ").append(Formats.dateTime(sale.getDateTime()))
                .append("\nCliente:  ").append(sale.getCustomer().getName())
                .append("\n          ").append(sale.getCustomer().getIdentification())
                .append("\nVendedor: ").append(sale.getRegisteredBy().getFullName())
                .append("\nPago:     ").append(sale.getPaymentMethod().getLabel())
                .append("\n----------------------------------------\n");
        for (SaleDetail detail : sale.getDetails()) {
            Product product = detail.getProduct();
            text.append(String.format("%-24s%n  %8s x %9.2f = %10.2f%n", Formats.cut(product.getName(), 24),
                    SwingSupport.number(detail.getQuantity()) + " " + product.getUnitOfMeasure().getSymbol(),
                    detail.getUnitPrice(), detail.calculateSubtotal()));
        }
        text.append("----------------------------------------\n")
                .append(String.format("%-14s%12.2f%n", "Subtotal:", sale.getSubtotal()))
                .append(String.format("%-14s%12.2f%n", "IVA " + TextFormat.percent(sale.getVatRate()) + ":",
                        sale.getVatAmount()))
                .append(String.format("%-14s%12.2f%n", "TOTAL:", sale.getTotal()));
        if (sale.isVoided()) {
            text.append("\nANULADA el ").append(Formats.dateTime(sale.getVoidDateTime())).append("\npor ")
                    .append(sale.getVoidedBy().getUsername()).append(". Motivo: ").append(sale.getVoidReason());
        }
        return text.toString();
    }

    /**
     * UC-09 Void sale: the products go back to the stock (VOIDED_SALE movements).
     */
    private void btnVoidActionPerformed() {
        int row = SwingSupport.selectedModelRow(tblSales);
        if (row < 0) {
            return;
        }
        Sale sale = shownSales.get(row);
        String reason = JOptionPane.showInputDialog(this, "Motivo de la anulación de la venta Nº " + sale.getNumber()
                + ":", "Anular venta", JOptionPane.WARNING_MESSAGE);
        if (reason == null) {
            return;
        }
        if (reason.isBlank()) {
            SwingSupport.showError(this, "El motivo de la anulación es obligatorio.");
            return;
        }
        if (!SwingSupport.confirm(this, "¿Anular la venta Nº " + sale.getNumber() + "?\nLos productos volverán al stock.")) {
            return;
        }
        if (SwingSupport.runAndSave(this, context, () -> salesManager.voidSale(sale, reason.trim()))) {
            SwingSupport.showInfo(this, "Venta anulada y stock restaurado.");
        }
        loadTable(canViewHistory ? salesManager.getAllSales() : salesManager.getVoidableSales());
    }
}
