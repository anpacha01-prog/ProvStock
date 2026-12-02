package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.SaleFilter;
import ec.edu.espe.provstock.model.SalesSummary;
import ec.edu.espe.provstock.model.User;
import ec.edu.espe.provstock.persistence.BackupManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Main window of ProvStock. The menus and the buttons only show the options that the
 * role of the user can use (FR-01.1), the same as MainMenu does in the console.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmProvStock extends JFrame {

    private final AppContext context;
    private final AccessManager accessManager;

    private JLabel lblWelcome;
    private JLabel lblProductsValue;
    private JLabel lblAlertsValue;
    private JLabel lblSalesValue;
    private JLabel lblVatValue;
    private JPanel pnlShortcuts;

    public FrmProvStock(AppContext context) {
        this.context = context;
        this.accessManager = context.getAccessManager();
        initComponents();
        refreshDashboard();
    }

    private void initComponents() {
        setTitle("ProvStock - Prov&Tec Materiales Eléctricos");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent evt) {
                itmExitActionPerformed();
            }
        });

        setJMenuBar(createMenuBar());

        User user = accessManager.getCurrentUser();
        JPanel pnlHeader = SwingSupport.createHeader("ProvStock",
                "Usuario: " + user.getFullName() + "  ·  Rol: " + user.getRole().getLabel());

        lblWelcome = new JLabel();
        lblWelcome.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblWelcome.setForeground(SwingSupport.PRIMARY);

        JPanel pnlCards = new JPanel(new GridLayout(1, 0, 12, 0));
        pnlCards.setOpaque(false);
        lblProductsValue = new JLabel();
        lblAlertsValue = new JLabel();
        lblSalesValue = new JLabel();
        lblVatValue = new JLabel();
        pnlCards.add(createCard("Productos activos", lblProductsValue, SwingSupport.PRIMARY_LIGHT));
        if (accessManager.checkPermission(Role.RECEIVE_ALERTS)) {
            pnlCards.add(createCard("Alertas de stock", lblAlertsValue, SwingSupport.DANGER));
        }
        pnlCards.add(createCard("Ventas de hoy", lblSalesValue, SwingSupport.SUCCESS));
        pnlCards.add(createCard("Tasa de IVA", lblVatValue, SwingSupport.ACCENT));

        pnlShortcuts = new JPanel(new GridLayout(0, 4, 12, 12));
        pnlShortcuts.setOpaque(false);
        addShortcuts();

        JPanel pnlShortcutsSection = new JPanel(new BorderLayout(0, 8));
        pnlShortcutsSection.setOpaque(false);
        JLabel lblShortcuts = new JLabel("Accesos rápidos");
        lblShortcuts.setFont(SwingSupport.LABEL_FONT.deriveFont(14f));
        lblShortcuts.setForeground(SwingSupport.PRIMARY);
        pnlShortcutsSection.add(lblShortcuts, BorderLayout.NORTH);
        pnlShortcutsSection.add(pnlShortcuts, BorderLayout.CENTER);

        JPanel pnlBody = new JPanel(new BorderLayout(0, 18));
        pnlBody.setBackground(SwingSupport.BACKGROUND);
        pnlBody.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        JPanel pnlShortcutsTop = new JPanel(new BorderLayout());
        pnlShortcutsTop.setOpaque(false);
        pnlShortcutsTop.add(pnlShortcutsSection, BorderLayout.NORTH);
        JPanel pnlTop = new JPanel(new BorderLayout(0, 14));
        pnlTop.setOpaque(false);
        pnlTop.add(lblWelcome, BorderLayout.NORTH);
        pnlTop.add(pnlCards, BorderLayout.CENTER);
        pnlBody.add(pnlTop, BorderLayout.NORTH);
        pnlBody.add(pnlShortcutsTop, BorderLayout.CENTER);

        JLabel lblFooter = new JLabel("  ProvStock v" + SwingSupport.VERSION
                + "  ·  ByteWorks, ESPE  ·  Datos en la carpeta \"data\" (JSON)");
        lblFooter.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblFooter.setForeground(Color.GRAY);
        lblFooter.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlHeader, BorderLayout.NORTH);
        getContentPane().add(pnlBody, BorderLayout.CENTER);
        getContentPane().add(lblFooter, BorderLayout.SOUTH);

        setSize(960, 600);
        setMinimumSize(new Dimension(860, 560));
        setLocationRelativeTo(null);
    }

    private JPanel createCard(String title, JLabel lblValue, Color color) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, color),
                BorderFactory.createEmptyBorder(14, 14, 18, 14)));
        card.setPreferredSize(new Dimension(200, 110));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblTitle.setForeground(Color.DARK_GRAY);
        lblValue.setFont(new Font("SansSerif", Font.BOLD, 26));
        lblValue.setForeground(color);
        card.add(lblTitle, BorderLayout.NORTH);
        card.add(lblValue, BorderLayout.CENTER);
        return card;
    }

    // =====================================================================
    // Menus
    // =====================================================================
    private JMenuBar createMenuBar() {
        JMenuBar mnbMain = new JMenuBar();

        JMenu mnuProvStock = new JMenu("ProvStock");
        mnuProvStock.add(createItem("Acerca de", this::itmAboutActionPerformed));
        mnuProvStock.add(createItem("Cambiar mi contraseña", () -> open(() -> new FrmChangePassword(this, context))));
        if (accessManager.checkPermission(Role.CREATE_BACKUP)) {
            mnuProvStock.add(createItem("Crear copia de seguridad", this::itmBackupActionPerformed));
        }
        mnuProvStock.addSeparator();
        mnuProvStock.add(createItem("Cerrar sesión", this::itmLogoutActionPerformed));
        mnuProvStock.add(createItem("Salir", this::itmExitActionPerformed));
        mnbMain.add(mnuProvStock);

        JMenu mnuProducts = new JMenu("Productos");
        addItem(mnuProducts, Role.MANAGE_PRODUCTS, "Gestionar productos", () -> new FrmProducts(this, context));
        if (!accessManager.checkPermission(Role.MANAGE_PRODUCTS)) {
            addItem(mnuProducts, Role.VIEW_PRODUCTS, "Buscar productos", () -> new FrmProducts(this, context));
        }
        addMenu(mnbMain, mnuProducts);

        JMenu mnuCustomers = new JMenu("Clientes");
        addItem(mnuCustomers, Role.MANAGE_CUSTOMERS, "Gestionar clientes", () -> new FrmCustomers(this, context, null));
        addMenu(mnbMain, mnuCustomers);

        JMenu mnuSales = new JMenu("Ventas");
        addItem(mnuSales, Role.REGISTER_SALE, "Registrar venta", () -> new FrmSale(this, context));
        addItem(mnuSales, Role.VIEW_SALES_HISTORY, "Historial de ventas", () -> new FrmSalesHistory(this, context));
        if (!accessManager.checkPermission(Role.VIEW_SALES_HISTORY)) {
            addItem(mnuSales, Role.REGISTER_SALE, "Anular venta", () -> new FrmSalesHistory(this, context));
        }
        if (accessManager.checkPermission(Role.UPDATE_VAT_RATE)) {
            mnuSales.addSeparator();
            mnuSales.add(createItem("Actualizar tasa de IVA", this::itmVatRateActionPerformed));
        }
        addMenu(mnbMain, mnuSales);

        JMenu mnuInventory = new JMenu("Inventario");
        addItem(mnuInventory, Role.VIEW_INVENTORY, "Consultar inventario",
                () -> new FrmInventory(this, context, FrmInventory.TAB_STOCK));
        addItem(mnuInventory, Role.RECEIVE_ALERTS, "Alertas de stock",
                () -> new FrmInventory(this, context, FrmInventory.TAB_ALERTS));
        addMenu(mnbMain, mnuInventory);

        JMenu mnuPurchases = new JMenu("Compras");
        addItem(mnuPurchases, Role.MANAGE_SUPPLIERS, "Gestionar proveedores", () -> new FrmSuppliers(this, context));
        addItem(mnuPurchases, Role.REGISTER_PURCHASE, "Registrar compra", () -> new FrmPurchase(this, context));
        addMenu(mnbMain, mnuPurchases);

        JMenu mnuReports = new JMenu("Reportes");
        addItem(mnuReports, Role.GENERATE_REPORTS, "Generar reportes (CSV)", () -> new FrmReports(this, context));
        addMenu(mnbMain, mnuReports);

        JMenu mnuUsers = new JMenu("Usuarios");
        addItem(mnuUsers, Role.MANAGE_USERS, "Gestionar usuarios", () -> new FrmUsers(this, context));
        addMenu(mnbMain, mnuUsers);

        JMenu mnuHelp = new JMenu("Ayuda");
        mnuHelp.add(createItem("Usuarios y permisos", this::itmHelpActionPerformed));
        mnbMain.add(mnuHelp);
        return mnbMain;
    }

    private JMenuItem createItem(String text, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(evt -> action.run());
        return item;
    }

    private void addItem(JMenu menu, String permission, String text, Supplier<JDialog> window) {
        if (accessManager.checkPermission(permission)) {
            menu.add(createItem(text, () -> open(window)));
        }
    }

    /**
     * A menu without options (the role can not use any of them) is not shown.
     */
    private void addMenu(JMenuBar menuBar, JMenu menu) {
        if (menu.getItemCount() > 0) {
            menuBar.add(menu);
        }
    }

    private void addShortcuts() {
        addShortcut(Role.REGISTER_SALE, "Registrar venta", () -> new FrmSale(this, context));
        addShortcut(Role.MANAGE_PRODUCTS, "Productos", () -> new FrmProducts(this, context));
        if (!accessManager.checkPermission(Role.MANAGE_PRODUCTS)) {
            addShortcut(Role.VIEW_PRODUCTS, "Buscar productos", () -> new FrmProducts(this, context));
        }
        addShortcut(Role.MANAGE_CUSTOMERS, "Clientes", () -> new FrmCustomers(this, context, null));
        addShortcut(Role.VIEW_INVENTORY, "Inventario", () -> new FrmInventory(this, context, FrmInventory.TAB_STOCK));
        addShortcut(Role.REGISTER_PURCHASE, "Registrar compra", () -> new FrmPurchase(this, context));
        addShortcut(Role.MANAGE_SUPPLIERS, "Proveedores", () -> new FrmSuppliers(this, context));
        addShortcut(Role.VIEW_SALES_HISTORY, "Historial de ventas", () -> new FrmSalesHistory(this, context));
        addShortcut(Role.GENERATE_REPORTS, "Reportes", () -> new FrmReports(this, context));
        addShortcut(Role.MANAGE_USERS, "Usuarios", () -> new FrmUsers(this, context));
        addShortcut(Role.RECEIVE_ALERTS, "Alertas de stock",
                () -> new FrmInventory(this, context, FrmInventory.TAB_ALERTS));
    }

    private void addShortcut(String permission, String text, Supplier<JDialog> window) {
        if (!accessManager.checkPermission(permission)) {
            return;
        }
        JButton button = SwingSupport.createButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setForeground(SwingSupport.PRIMARY);
        button.setPreferredSize(new Dimension(180, 46));
        button.addActionListener(evt -> open(window));
        pnlShortcuts.add(button);
    }

    /**
     * Opens a window of a module. They are modal: when the user closes it, the
     * dashboard is updated with the new data.
     */
    private void open(Supplier<JDialog> window) {
        SwingSupport.runSafely(this, () -> {
            JDialog dialog = window.get();
            dialog.setVisible(true);
        });
        refreshDashboard();
    }

    // =====================================================================
    // Dashboard
    // =====================================================================
    public void showWelcome(User user) {
        int alerts = context.getStockMonitor().countAlerts();
        //FR-08.1: the minimum stock is checked when a user that receives alerts logs in
        if (accessManager.checkPermission(Role.RECEIVE_ALERTS) && alerts > 0) {
            SwingSupport.showInfo(this, "Bienvenido/a, " + user.getFullName() + ".\n\n¡ATENCIÓN! Hay " + alerts
                    + " producto(s) con stock bajo.\nRevise Inventario > Alertas de stock.");
        }
    }

    private void refreshDashboard() {
        User user = accessManager.getCurrentUser();
        if (user == null) {
            return;
        }
        lblWelcome.setText("Bienvenido/a, " + user.getFullName());
        lblProductsValue.setText(String.valueOf(context.getProductCatalog().getActiveProducts().size()));
        lblAlertsValue.setText(String.valueOf(context.getStockMonitor().countAlerts()));
        LocalDate today = LocalDate.now();
        SalesSummary summary = context.getSalesManager().summarize(
                context.getSalesManager().filterSales(new SaleFilter().from(today).to(today)));
        lblSalesValue.setText("<html>" + summary.getSalesCount() + " <span style='font-size:12px'>("
                + SwingSupport.money(summary.getTotal()) + ")</span></html>");
        lblVatValue.setText(TextFormat.percent(context.getSalesManager().getVatRate()));
    }

    // =====================================================================
    // Actions of the menu ProvStock
    // =====================================================================
    private void itmAboutActionPerformed() {
        JLabel lblAbout = new JLabel("<html><h2>ProvStock v" + SwingSupport.VERSION + "</h2>"
                + "Sistema de ventas e inventario de Prov&amp;Tec Materiales Eléctricos.<br><br>"
                + "<b>ByteWorks</b> - Universidad de las Fuerzas Armadas ESPE<br>"
                + "Pachacama Andres · Parra Carlos · Paucar Matias<br><br>"
                + "Datos: archivos JSON (carpeta data) · Reportes: CSV (carpeta reports)<br>"
                + "Contraseñas: SHA-256 con salt</html>", new LogoIcon(56), SwingConstants.LEFT);
        lblAbout.setIconTextGap(16);
        JOptionPane.showMessageDialog(this, lblAbout, "Acerca de ProvStock", JOptionPane.PLAIN_MESSAGE);
    }

    private void itmHelpActionPerformed() {
        User user = accessManager.getCurrentUser();
        StringBuilder text = new StringBuilder("Rol: " + user.getRole().getLabel() + "\n\nPermisos:\n");
        for (String permission : user.getRole().getPermissions()) {
            text.append("  • ").append(permission).append("\n");
        }
        SwingSupport.showInfo(this, text.toString());
    }

    /**
     * NFR-07: the owner can make a backup of the JSON files at any moment.
     */
    private void itmBackupActionPerformed() {
        SwingSupport.runSafely(this, () -> {
            accessManager.requirePermission(Role.CREATE_BACKUP);
            try {
                Path folder = context.getBackupManager().createBackup();
                SwingSupport.showInfo(this, "Copia de seguridad creada en:\n" + folder.toAbsolutePath()
                        + "\n\n(Se guardan las últimas " + BackupManager.MAXIMUM_BACKUPS + ".)");
            } catch (IOException e) {
                SwingSupport.showError(this, "No se pudo crear la copia de seguridad: " + e.getMessage());
            }
        });
    }

    /**
     * UC-10 Update VAT rate.
     */
    private void itmVatRateActionPerformed() {
        String current = TextFormat.percent(context.getSalesManager().getVatRate());
        String text = JOptionPane.showInputDialog(this, "Tasa de IVA actual: " + current
                + "\nNueva tasa en porcentaje (por ejemplo 15 o 12,5):", "Actualizar tasa de IVA",
                JOptionPane.QUESTION_MESSAGE);
        if (text == null || text.isBlank()) {
            return;
        }
        SwingSupport.runSafely(this, () -> {
            BigDecimal newRate;
            try {
                newRate = new BigDecimal(text.trim().replace(',', '.')).movePointLeft(2);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Escriba un número válido, por ejemplo 15.");
            }
            context.getSalesManager().checkVatRate(newRate);
            if (SwingSupport.confirm(this, "¿Cambiar el IVA a " + TextFormat.percent(newRate)
                    + "?\nSolo afecta a las ventas nuevas.")) {
                context.getSalesManager().updateVatRate(newRate);
                SwingSupport.saveData(this, context);
                SwingSupport.showInfo(this, "Tasa de IVA actualizada a "
                        + TextFormat.percent(context.getSalesManager().getVatRate()) + ".");
            }
        });
        refreshDashboard();
    }

    private void itmLogoutActionPerformed() {
        if (SwingSupport.confirm(this, "¿Cerrar sesión?")) {
            accessManager.logout();
            FrmLogin frmLogin = new FrmLogin(context);
            this.dispose();
            frmLogin.setVisible(true);
        }
    }

    private void itmExitActionPerformed() {
        if (SwingSupport.confirm(this, "¿Salir de ProvStock?")) {
            SwingSupport.saveData(this, context);
            System.exit(0);
        }
    }
}
