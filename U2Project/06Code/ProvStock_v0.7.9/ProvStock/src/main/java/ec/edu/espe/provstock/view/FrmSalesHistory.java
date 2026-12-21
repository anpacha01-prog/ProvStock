package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.SalesManager;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleDetail;
import ec.edu.espe.provstock.model.SaleFilter;
import ec.edu.espe.provstock.model.SaleStatus;
import ec.edu.espe.provstock.model.SalesSummary;
import ec.edu.espe.provstock.model.User;
import ec.edu.espe.provstock.utils.Formats;
import java.awt.Color;
import java.awt.Component;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * UC-16 View sales history (RF07) and UC-09 Void sale (RF04), as a JFrame Form.
 * The owner filters the sales by dates, salesperson, customer and state (SaleFilter), sees the
 * totals of the listed sales (the voided ones are not added) and the detail of each sale, and
 * can void any sale. A salesperson opens it from "Anular venta": the window shows only the
 * sales that he or she can void (his or her own sales of today, OI-06). When a sale is voided
 * the products go back to the stock (UC-11) and the sale keeps who voided it, when and why.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmSalesHistory extends javax.swing.JFrame {

    private final AppContext context;
    private final SalesManager salesManager;
    //true when a salesperson opens the window only to void his or her sales of today
    private final boolean voidOnly;
    private final List<Sale> shownSales = new ArrayList<>();
    private Sale selectedSale;

    /**
     * Creates new form FrmSalesHistory
     *
     * @param voidOnly true to show only the sales that the user can void now
     */
    public FrmSalesHistory(AppContext context, boolean voidOnly) {
        this.context = context;
        this.salesManager = context.getSalesManager();
        this.voidOnly = voidOnly;
        if (voidOnly) {
            context.getAccessManager().requirePermission(Role.REGISTER_SALE);
        } else {
            context.getAccessManager().requirePermission(Role.VIEW_SALES_HISTORY);
        }
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        prepareComponents();
        if (voidOnly) {
            loadTable(salesManager.getVoidableSales());
        } else {
            showToday();
        }
        showSale(null);
        context.onRestore(this, () -> {
            selectedSale = null;
            searchSales();
        });
    }

    private void prepareComponents() {
        List<User> users = new ArrayList<>(context.getAccessManager().getUsers());
        SwingSupport.fillCombo(cmbSalesperson, users.toArray(new User[0]), "Todos los vendedores");
        cmbSalesperson.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                    boolean cellHasFocus) {
                String text = value instanceof User user ? user.getUsername() + " · " + user.getFullName()
                        : "Todos los vendedores";
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
        SwingSupport.fillCombo(cmbStatus, SaleStatus.values(), "Todos los estados");
        for (JTable table : new JTable[]{tblSales, tblDetail}) {
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setRowHeight(24);
            table.setFillsViewportHeight(true);
            table.getTableHeader().setReorderingAllowed(false);
        }
        tblSales.setDefaultRenderer(Object.class, new SaleRenderer());
        tblDetail.setDefaultRenderer(Object.class, new DetailRenderer());
        SwingSupport.setColumnWidths(tblSales, 50, 120, 200, 90, 100, 80, 90);
        SwingSupport.setColumnWidths(tblDetail, 180, 50, 70, 80);
        tblSales.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                int row = SwingSupport.selectedModelRow(tblSales);
                showSale(row < 0 ? null : shownSales.get(row));
            }
        });
        if (voidOnly) {
            setTitle("Anular venta");
            lblTitle.setText("Anular venta");
            lblSubtitle.setText("Sus ventas de hoy que todavía puede anular (OI-06). Los productos vuelven al stock.");
            for (JComponent filter : new JComponent[]{lblStartDate, txtStartDate, lblEndDate, txtEndDate, lblSalesperson,
                cmbSalesperson, lblStatus, cmbStatus, lblCustomer, txtCustomer, btnSearch, btnToday, lblDateHint}) {
                filter.setVisible(false);
            }
        }
    }

    // =====================================================================
    // Search (UC-16)
    // =====================================================================
    private void showToday() {
        String today = Formats.date(LocalDate.now());
        txtStartDate.setText(today);
        txtEndDate.setText(today);
        cmbSalesperson.setSelectedIndex(0);
        cmbStatus.setSelectedIndex(0);
        txtCustomer.setText("");
        searchSales();
    }

    private void searchSales() {
        if (voidOnly) {
            loadTable(salesManager.getVoidableSales());
            return;
        }
        SwingSupport.runSafely(this, () -> {
            SaleFilter filter = new SaleFilter()
                    .from(SwingSupport.toOptionalDate(txtStartDate.getText(), "Desde"))
                    .to(SwingSupport.toOptionalDate(txtEndDate.getText(), "Hasta"))
                    .bySalesperson(SwingSupport.selected(cmbSalesperson))
                    .withStatus(SwingSupport.selected(cmbStatus));
            String customer = txtCustomer.getText().trim();
            if (!customer.isEmpty()) {
                filter.byCustomer(context.getCustomerManager().findByIdentification(customer));
            }
            loadTable(salesManager.filterSales(filter));
        });
    }

    private void loadTable(List<Sale> sales) {
        Sale keep = selectedSale;
        SwingSupport.clearSelection(tblSales);
        shownSales.clear();
        shownSales.addAll(sales);
        DefaultTableModel model = (DefaultTableModel) tblSales.getModel();
        model.setRowCount(0);
        for (Sale sale : sales) {
            model.addRow(new Object[]{String.format("%04d", sale.getNumber()), Formats.dateTime(sale.getDateTime()),
                sale.getCustomer().getName(), sale.getRegisteredBy().getUsername(),
                SwingSupport.label(sale.getPaymentMethod()), sale.getStatus().getLabel(),
                SwingSupport.money(sale.getTotal())});
        }
        //RF07: totals of the listed sales; the voided sales are counted apart and not added
        SalesSummary summary = salesManager.summarize(sales);
        lblSummary.setText(String.format("Ventas %d · subtotal %s · IVA %s · total %s · ticket %s · anuladas %d",
                summary.getSalesCount(), SwingSupport.money(summary.getSubtotal()),
                SwingSupport.money(summary.getVatAmount()), SwingSupport.money(summary.getTotal()),
                SwingSupport.money(summary.getAverageTicket()), summary.getVoidedCount()));
        int row = shownSales.indexOf(keep);
        if (row >= 0) {
            int viewRow = tblSales.convertRowIndexToView(row);
            tblSales.setRowSelectionInterval(viewRow, viewRow);
        } else {
            showSale(null);
        }
    }

    // =====================================================================
    // Detail of the selected sale
    // =====================================================================
    private void showSale(Sale sale) {
        selectedSale = sale;
        DefaultTableModel model = (DefaultTableModel) tblDetail.getModel();
        model.setRowCount(0);
        txtVoidReason.setText("");
        if (sale == null) {
            lblDetailTitle.setText("Detalle de la venta");
            lblDetailInfo.setText(shownSales.isEmpty() && voidOnly
                    ? "<html>No tiene ventas de hoy para anular. La propietaria puede anular las demás.</html>"
                    : "Seleccione una venta de la tabla");
            lblDetailTotals.setText(" ");
            lblVoidInfo.setText("<html>Los productos vuelven al stock (UC-11).</html>");
            enableVoid(false);
            return;
        }
        lblDetailTitle.setText(String.format("Venta Nº %04d", sale.getNumber()));
        lblDetailInfo.setText("<html>" + sale.getCustomer().getName() + " · " + sale.getCustomer().getIdentificationNumber()
                + "<br>" + Formats.dateTime(sale.getDateTime()) + " · vendedor " + sale.getRegisteredBy().getUsername()
                + "<br>Pago: " + SwingSupport.label(sale.getPaymentMethod()) + "</html>");
        for (SaleDetail detail : sale.getDetails()) {
            model.addRow(new Object[]{detail.getProduct().getName(), SwingSupport.number(detail.getQuantity()),
                SwingSupport.money(detail.getUnitPrice()), SwingSupport.money(detail.calculateSubtotal())});
        }
        lblDetailTotals.setText("<html><div style='text-align:right'>Subtotal " + SwingSupport.money(sale.getSubtotal())
                + "<br>IVA " + TextFormat.percent(sale.getVatRate()) + "  " + SwingSupport.money(sale.getVatAmount())
                + "<br><b>Total " + SwingSupport.money(sale.getTotal()) + "</b></div></html>");
        if (sale.isVoided()) {
            lblVoidInfo.setText("<html><b>Anulada</b> el " + Formats.dateTime(sale.getVoidDateTime()) + " por "
                    + sale.getVoidedBy().getUsername() + ". Motivo: " + sale.getVoidReason() + "</html>");
            enableVoid(false);
        } else if (!salesManager.canVoid(sale)) {
            lblVoidInfo.setText("<html>Solo puede anular sus ventas de hoy; pida a la propietaria que la anule.</html>");
            enableVoid(false);
        } else {
            lblVoidInfo.setText("<html>Los productos vuelven al stock (UC-11).</html>");
            enableVoid(true);
        }
    }

    private void enableVoid(boolean enabled) {
        txtVoidReason.setEnabled(enabled);
        btnVoid.setEnabled(enabled);
    }

    // =====================================================================
    // Void (UC-09)
    // =====================================================================
    private void voidSale() {
        if (selectedSale == null) {
            SwingSupport.showError(this, "Seleccione una venta de la tabla.");
            return;
        }
        Sale sale = selectedSale;
        if (txtVoidReason.getText().isBlank()) {
            SwingSupport.showError(this, "Escriba el motivo de la anulación.");
            txtVoidReason.requestFocusInWindow();
            return;
        }
        if (!SwingSupport.confirm(this, String.format("¿Anular la venta Nº %04d de %s por %s?%nLos productos vuelven al "
                + "stock y la venta queda registrada como anulada.", sale.getNumber(), sale.getCustomer().getName(),
                SwingSupport.money(sale.getTotal())))) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context,
                () -> salesManager.voidSale(sale, txtVoidReason.getText().trim()));
        if (done) {
            SwingSupport.showInfo(this, String.format("Venta Nº %04d anulada. Los productos volvieron al stock.",
                    sale.getNumber()));
            searchSales();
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
        lblStartDate = new javax.swing.JLabel();
        txtStartDate = new javax.swing.JTextField();
        lblEndDate = new javax.swing.JLabel();
        txtEndDate = new javax.swing.JTextField();
        lblSalesperson = new javax.swing.JLabel();
        cmbSalesperson = new javax.swing.JComboBox<>();
        lblStatus = new javax.swing.JLabel();
        cmbStatus = new javax.swing.JComboBox<>();
        lblCustomer = new javax.swing.JLabel();
        txtCustomer = new javax.swing.JTextField();
        btnSearch = new javax.swing.JButton();
        btnToday = new javax.swing.JButton();
        lblDateHint = new javax.swing.JLabel();
        scrSales = new javax.swing.JScrollPane();
        tblSales = new javax.swing.JTable();
        pnlSummary = new javax.swing.JPanel();
        lblSummaryTitle = new javax.swing.JLabel();
        lblSummary = new javax.swing.JLabel();
        lblDetailTitle = new javax.swing.JLabel();
        lblDetailInfo = new javax.swing.JLabel();
        scrDetail = new javax.swing.JScrollPane();
        tblDetail = new javax.swing.JTable();
        lblDetailTotals = new javax.swing.JLabel();
        pnlVoid = new javax.swing.JPanel();
        lblVoidTitle = new javax.swing.JLabel();
        lblVoidInfo = new javax.swing.JLabel();
        lblVoidReason = new javax.swing.JLabel();
        txtVoidReason = new javax.swing.JTextField();
        btnVoid = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Historial de ventas");

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Historial de ventas");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Buscar ventas por fecha, vendedor, cliente y estado; ver el detalle y anular (RF07, RF04)");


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

        lblStartDate.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblStartDate.setForeground(new java.awt.Color(82, 82, 82));
        lblStartDate.setText("Desde");

        txtStartDate.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtStartDate.setText("");
        txtStartDate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtStartDateActionPerformed(evt);
            }
        });

        lblEndDate.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblEndDate.setForeground(new java.awt.Color(82, 82, 82));
        lblEndDate.setText("Hasta");

        txtEndDate.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtEndDate.setText("");
        txtEndDate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtEndDateActionPerformed(evt);
            }
        });

        lblSalesperson.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblSalesperson.setForeground(new java.awt.Color(82, 82, 82));
        lblSalesperson.setText("Vendedor");


        lblStatus.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(82, 82, 82));
        lblStatus.setText("Estado");


        lblCustomer.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblCustomer.setForeground(new java.awt.Color(82, 82, 82));
        lblCustomer.setText("Cliente (identificación)");

        txtCustomer.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtCustomer.setText("");
        txtCustomer.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtCustomerActionPerformed(evt);
            }
        });

        btnSearch.setBackground(new java.awt.Color(234, 88, 12));
        btnSearch.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setText("Buscar");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });

        btnToday.setText("Hoy");
        btnToday.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnTodayActionPerformed(evt);
            }
        });

        lblDateHint.setFont(new java.awt.Font("Inter", 0, 11)); // NOI18N
        lblDateHint.setForeground(new java.awt.Color(82, 82, 82));
        lblDateHint.setText("Fechas en dd/mm/aaaa (opcionales)");

        tblSales.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "N.º", "Fecha", "Cliente", "Vendedor", "Pago", "Estado", "Total"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrSales.setViewportView(tblSales);

        pnlSummary.setBackground(new java.awt.Color(255, 255, 255));
        lblSummaryTitle.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblSummaryTitle.setForeground(new java.awt.Color(82, 82, 82));
        lblSummaryTitle.setText("Totales de las ventas listadas (sin las anuladas)");

        lblSummary.setFont(new java.awt.Font("JetBrains Mono", 1, 12)); // NOI18N
        lblSummary.setForeground(new java.awt.Color(17, 17, 17));
        lblSummary.setText(" ");


        javax.swing.GroupLayout pnlSummaryLayout = new javax.swing.GroupLayout(pnlSummary);
        pnlSummary.setLayout(pnlSummaryLayout);
        pnlSummaryLayout.setHorizontalGroup(
            pnlSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSummaryLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblSummaryTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 500, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 248, Short.MAX_VALUE))
            .addGroup(pnlSummaryLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblSummary, javax.swing.GroupLayout.PREFERRED_SIZE, 740, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 8, Short.MAX_VALUE))
        );
        pnlSummaryLayout.setVerticalGroup(
            pnlSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSummaryLayout.createSequentialGroup()
                .addGap(6, 6, 6)
                .addComponent(lblSummaryTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 40, Short.MAX_VALUE))
            .addGroup(pnlSummaryLayout.createSequentialGroup()
                .addGap(28, 28, 28)
                .addComponent(lblSummary, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 10, Short.MAX_VALUE))
        );

        lblDetailTitle.setFont(new java.awt.Font("Space Grotesk", 1, 16)); // NOI18N
        lblDetailTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblDetailTitle.setText("Detalle de la venta");

        lblDetailInfo.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblDetailInfo.setForeground(new java.awt.Color(82, 82, 82));
        lblDetailInfo.setText("Seleccione una venta de la tabla");

        tblDetail.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Producto", "Cant.", "P. unit.", "Subtotal"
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

        lblDetailTotals.setFont(new java.awt.Font("JetBrains Mono", 0, 12)); // NOI18N
        lblDetailTotals.setForeground(new java.awt.Color(17, 17, 17));
        lblDetailTotals.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblDetailTotals.setText(" ");

        pnlVoid.setBackground(new java.awt.Color(255, 255, 255));
        lblVoidTitle.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblVoidTitle.setForeground(new java.awt.Color(185, 28, 28));
        lblVoidTitle.setText("Anular venta");

        lblVoidInfo.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblVoidInfo.setForeground(new java.awt.Color(82, 82, 82));
        lblVoidInfo.setText("Los productos vuelven al stock (UC-11).");

        lblVoidReason.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblVoidReason.setText("Motivo:");

        txtVoidReason.setText("");
        txtVoidReason.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtVoidReasonActionPerformed(evt);
            }
        });

        btnVoid.setBackground(new java.awt.Color(185, 28, 28));
        btnVoid.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnVoid.setForeground(new java.awt.Color(255, 255, 255));
        btnVoid.setText("Anular venta");
        btnVoid.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnVoidActionPerformed(evt);
            }
        });


        javax.swing.GroupLayout pnlVoidLayout = new javax.swing.GroupLayout(pnlVoid);
        pnlVoid.setLayout(pnlVoidLayout);
        pnlVoidLayout.setHorizontalGroup(
            pnlVoidLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblVoidTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 356, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblVoidInfo, javax.swing.GroupLayout.PREFERRED_SIZE, 356, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblVoidReason, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 288, Short.MAX_VALUE))
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(90, 90, 90)
                .addComponent(txtVoidReason, javax.swing.GroupLayout.PREFERRED_SIZE, 278, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(190, 190, 190)
                .addComponent(btnVoid, javax.swing.GroupLayout.PREFERRED_SIZE, 178, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );
        pnlVoidLayout.setVerticalGroup(
            pnlVoidLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addComponent(lblVoidTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 128, Short.MAX_VALUE))
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(lblVoidInfo, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 86, Short.MAX_VALUE))
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(74, 74, 74)
                .addComponent(lblVoidReason, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 56, Short.MAX_VALUE))
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(74, 74, 74)
                .addComponent(txtVoidReason, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 56, Short.MAX_VALUE))
            .addGroup(pnlVoidLayout.createSequentialGroup()
                .addGap(110, 110, 110)
                .addComponent(btnVoid, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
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
                .addComponent(lblStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 1058, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(txtStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 1058, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(130, 130, 130)
                .addComponent(lblEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 940, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(130, 130, 130)
                .addComponent(txtEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 940, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(248, 248, 248)
                .addComponent(lblSalesperson, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 762, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(248, 248, 248)
                .addComponent(cmbSalesperson, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 762, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(426, 426, 426)
                .addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 614, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(426, 426, 426)
                .addComponent(cmbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 614, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(574, 574, 574)
                .addComponent(lblCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 436, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(574, 574, 574)
                .addComponent(txtCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 436, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(752, 752, 752)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 328, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(858, 858, 858)
                .addComponent(btnToday, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 242, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(946, 946, 946)
                .addComponent(lblDateHint, javax.swing.GroupLayout.PREFERRED_SIZE, 222, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrSales, javax.swing.GroupLayout.PREFERRED_SIZE, 760, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 408, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(pnlSummary, javax.swing.GroupLayout.PREFERRED_SIZE, 760, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 408, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(788, 788, 788)
                .addComponent(lblDetailTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(788, 788, 788)
                .addComponent(lblDetailInfo, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(788, 788, 788)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(788, 788, 788)
                .addComponent(lblDetailTotals, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(788, 788, 788)
                .addComponent(pnlVoid, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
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
                .addGap(0, 616, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(64, 64, 64)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 612, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(txtStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 556, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(txtEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 556, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblSalesperson, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(cmbSalesperson, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 556, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(cmbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 556, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(78, 78, 78)
                .addComponent(lblCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 584, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(txtCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 556, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 556, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(btnToday, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 556, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(100, 100, 100)
                .addComponent(lblDateHint, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 560, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(134, 134, 134)
                .addComponent(scrSales, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 126, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(562, 562, 562)
                .addComponent(pnlSummary, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 54, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(134, 134, 134)
                .addComponent(lblDetailTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 522, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(160, 160, 160)
                .addComponent(lblDetailInfo, javax.swing.GroupLayout.PREFERRED_SIZE, 70, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 450, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(234, 234, 234)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 276, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(408, 408, 408)
                .addComponent(lblDetailTotals, javax.swing.GroupLayout.PREFERRED_SIZE, 54, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 218, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(470, 470, 470)
                .addComponent(pnlVoid, javax.swing.GroupLayout.PREFERRED_SIZE, 156, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 54, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(638, 638, 638)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void txtStartDateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtStartDateActionPerformed
        txtEndDate.requestFocusInWindow();
    }//GEN-LAST:event_txtStartDateActionPerformed

    private void txtEndDateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtEndDateActionPerformed
        searchSales();
    }//GEN-LAST:event_txtEndDateActionPerformed

    private void txtCustomerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtCustomerActionPerformed
        searchSales();
    }//GEN-LAST:event_txtCustomerActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        searchSales();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnTodayActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTodayActionPerformed
        showToday();
    }//GEN-LAST:event_btnTodayActionPerformed

    private void txtVoidReasonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtVoidReasonActionPerformed
        voidSale();
    }//GEN-LAST:event_txtVoidReasonActionPerformed

    private void btnVoidActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVoidActionPerformed
        voidSale();
    }//GEN-LAST:event_btnVoidActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    /**
     * Numbers in JetBrains Mono; the voided sales in light red with gray text.
     */
    private class SaleRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            component.setFont(modelColumn == 0 || modelColumn == 1 || modelColumn == 6 ? SwingSupport.MONOSPACED_FONT
                    : table.getFont());
            setHorizontalAlignment(modelColumn == 6 ? RIGHT : LEFT);
            Sale sale = shownSales.get(table.convertRowIndexToModel(row));
            if (!isSelected) {
                component.setBackground(sale.isVoided() ? new Color(0xFC, 0xEB, 0xEB) : Color.WHITE);
                component.setForeground(sale.isVoided() ? SwingSupport.MUTED : SwingSupport.INK);
                if (modelColumn == 5) {
                    component.setForeground(sale.isVoided() ? SwingSupport.DANGER : SwingSupport.SUCCESS);
                }
            }
            return component;
        }
    }

    /**
     * Quantities and money in JetBrains Mono, to the right.
     */
    private static class DetailRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            boolean number = table.convertColumnIndexToModel(column) > 0;
            component.setFont(number ? SwingSupport.MONOSPACED_FONT : table.getFont());
            setHorizontalAlignment(number ? RIGHT : LEFT);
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
    private javax.swing.JButton btnToday;
    private javax.swing.JButton btnVoid;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.User> cmbSalesperson;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.SaleStatus> cmbStatus;
    private javax.swing.JLabel lblCustomer;
    private javax.swing.JLabel lblDateHint;
    private javax.swing.JLabel lblDetailInfo;
    private javax.swing.JLabel lblDetailTitle;
    private javax.swing.JLabel lblDetailTotals;
    private javax.swing.JLabel lblEndDate;
    private javax.swing.JLabel lblSalesperson;
    private javax.swing.JLabel lblStartDate;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblSummary;
    private javax.swing.JLabel lblSummaryTitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblVoidInfo;
    private javax.swing.JLabel lblVoidReason;
    private javax.swing.JLabel lblVoidTitle;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlSummary;
    private javax.swing.JPanel pnlVoid;
    private javax.swing.JScrollPane scrDetail;
    private javax.swing.JScrollPane scrSales;
    private javax.swing.JTable tblDetail;
    private javax.swing.JTable tblSales;
    private javax.swing.JTextField txtCustomer;
    private javax.swing.JTextField txtEndDate;
    private javax.swing.JTextField txtStartDate;
    private javax.swing.JTextField txtVoidReason;
    // End of variables declaration//GEN-END:variables
}
