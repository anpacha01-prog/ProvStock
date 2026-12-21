package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.User;
import ec.edu.espe.provstock.persistence.BackupManager;
import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

/**
 * Main window of ProvStock (JFrame Form). It has ONLY MENUS, with the same organization as the
 * menus of the console (MainMenu): each role sees only the options it can use (FR-01.1); every
 * option opens its own JFrame Form. The status bar shows the user, the role, where the data is
 * (MongoDB Atlas or the JSON files) and the stock alerts.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmProvStock extends javax.swing.JFrame {

    private final AppContext context;
    private final AccessManager accessManager;
    //the window that is open, by name: there is only one, so the way back is always clear
    private final Map<String, JFrame> windows = new HashMap<>();

    /**
     * Creates new form FrmProvStock
     */
    public FrmProvStock(AppContext context) {
        this.context = context;
        this.accessManager = context.getAccessManager();
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        prepareMenus();
        showUserData();
        context.onRestore(this, this::updateAlerts);
        lblStatusAlerts.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        lblStatusAlerts.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                openStockAlerts();
            }
        });
        addWindowFocusListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowGainedFocus(java.awt.event.WindowEvent evt) {
                updateAlerts();
            }
        });
    }

    // =====================================================================
    // Menus by role
    // =====================================================================
    /**
     * Each option is shown only if the role has its permission; the options without a window
     * yet are disabled. A menu without visible options is hidden.
     */
    private void prepareMenus() {
        boolean manageProducts = accessManager.checkPermission(Role.MANAGE_PRODUCTS);
        boolean viewHistory = accessManager.checkPermission(Role.VIEW_SALES_HISTORY);
        option(itmAbout, null);
        option(itmChangePassword, null);
        option(itmBackup, Role.CREATE_BACKUP);
        option(itmLogout, null);
        option(itmExit, null);
        //one option for the window of products: the salesperson can only search in it
        option(itmManageProducts, Role.VIEW_PRODUCTS);
        itmManageProducts.setText(manageProducts ? "Gestionar productos" : "Buscar productos");
        option(itmManageCustomers, Role.MANAGE_CUSTOMERS);
        option(itmRegisterSale, Role.REGISTER_SALE);
        option(itmSalesHistory, Role.VIEW_SALES_HISTORY);
        option(itmVoidSale, Role.REGISTER_SALE);
        itmVoidSale.setVisible(itmVoidSale.isVisible() && !viewHistory);
        option(itmVatRate, Role.UPDATE_VAT_RATE);
        option(itmInventory, Role.VIEW_INVENTORY);
        option(itmStockAlerts, Role.RECEIVE_ALERTS);
        option(itmSuppliers, Role.MANAGE_SUPPLIERS);
        option(itmRegisterPurchase, Role.REGISTER_PURCHASE);
        option(itmPurchasesHistory, Role.REGISTER_PURCHASE);
        option(itmReports, Role.GENERATE_REPORTS);
        option(itmManageUsers, Role.MANAGE_USERS);
        option(itmHelp, null);
        for (JMenu menu : new JMenu[]{mnuProducts, mnuCustomers, mnuSales, mnuInventory, mnuPurchases, mnuReports,
            mnuUsers}) {
            menu.setVisible(hasVisibleOptions(menu));
        }
        itmRegisterSale.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
        itmManageProducts.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK));
        itmReports.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK));
        itmInventory.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK));
        itmSalesHistory.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_H, InputEvent.CTRL_DOWN_MASK));
        itmExit.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
    }

    /**
     * @param permission null if every user can use the option
     */
    private void option(JMenuItem item, String permission) {
        item.setVisible(permission == null || accessManager.checkPermission(permission));
    }

    private boolean hasVisibleOptions(JMenu menu) {
        for (Component component : menu.getMenuComponents()) {
            if (component.isVisible()) {
                return true;
            }
        }
        return false;
    }

    private void showUserData() {
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        User user = accessManager.getCurrentUser();
        lblUser.setText("Usuario: " + user.getFullName() + "  ·  Rol: " + user.getRole().getLabel());
        lblWelcome.setText("Bienvenido/a, " + user.getFullName());
        //the cube of the main window moves: a layer turns every few seconds and when the mouse passes over it
        lblLogo.setIcon(new CubeIcon(Cube3D.mainCube(), 240).animate(lblLogo));
        lblLogo.setToolTipText("Pase el mouse sobre el cubo");
        showShortcuts();
        updateAlerts();
        lblStatusUser.setText(user.getUsername() + "  ·  " + user.getRole().getLabel());
        if (context.isDatabaseConnected()) {
            lblStatusDatabase.setText("●  " + context.getFileManager().getStorageName());
            lblStatusDatabase.setForeground(SwingSupport.TEAL);
        } else {
            lblStatusDatabase.setText("●  Sin base de datos: " + context.getFileManager().getStorageName());
            lblStatusDatabase.setForeground(SwingSupport.WARNING);
        }
        lblStatusDate.setText(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    /**
     * The keyboard shortcuts of the options that this role can use.
     */
    private void showShortcuts() {
        StringBuilder text = new StringBuilder("<html>");
        for (JMenuItem item : new JMenuItem[]{itmRegisterSale, itmSalesHistory, itmManageProducts,
            itmInventory, itmReports, itmExit}) {
            if (item.isVisible() && item.getAccelerator() != null) {
                text.append("Ctrl+").append(KeyEvent.getKeyText(item.getAccelerator().getKeyCode())).append("  ")
                        .append(item.getText()).append("<br>");
            }
        }
        lblShortcuts.setText(text.append("</html>").toString());
    }

    /**
     * UC-18: the status bar shows how many products have low stock; a click opens the alerts.
     * It is updated every time the main window gets the focus again.
     */
    private void updateAlerts() {
        boolean receivesAlerts = accessManager.checkPermission(Role.RECEIVE_ALERTS);
        int alerts = receivesAlerts ? context.getStockMonitor().countAlerts() : 0;
        lblStatusAlerts.setVisible(alerts > 0);
        lblStatusAlerts.setText("▲ " + alerts + (alerts == 1 ? " alerta de stock" : " alertas de stock"));
    }

    private void openStockAlerts() {
        openWindow("alerts", () -> new FrmStockAlerts(context, this::openPurchaseWith));
        if (windows.get("alerts") instanceof FrmStockAlerts alerts) {
            alerts.loadAlerts();
        }
    }

    /**
     * From the stock alerts: the purchase window opens with the suggested products.
     */
    private void openPurchaseWith(java.util.List<ec.edu.espe.provstock.model.Product> products) {
        openWindow("purchase", () -> new FrmPurchase(context));
        if (windows.get("purchase") instanceof FrmPurchase frmPurchase) {
            frmPurchase.addSuggestedProducts(products);
        }
    }

    // =====================================================================
    // Windows (only one at a time)
    // =====================================================================
    /**
     * Opens a window; if it is already open, it comes to the front. The other window that was open
     * is closed first, so the screen does not fill with windows; if it has something without
     * saving (a sale or a purchase), it asks, and the user can stay there.
     *
     * @param name kind of window (for example "products")
     * @param creator creates the window (it can throw SecurityException if the role has no
     * permission)
     */
    private void openWindow(String name, Supplier<JFrame> creator) {
        JFrame window = windows.get(name);
        if (window != null && window.isDisplayable()) {
            window.setState(JFrame.NORMAL);
            window.toFront();
            return;
        }
        if (!closeOtherWindow()) {
            return;
        }
        SwingSupport.runSafely(this, () -> {
            JFrame created = creator.get();
            created.setLocationRelativeTo(this);
            windows.put(name, created);
            created.setVisible(true);
        });
    }

    /**
     * @return false if the user decided to stay in the window that is open
     */
    private boolean closeOtherWindow() {
        for (JFrame window : new java.util.ArrayList<>(windows.values())) {
            window.dispatchEvent(new java.awt.event.WindowEvent(window, java.awt.event.WindowEvent.WINDOW_CLOSING));
            if (window.isDisplayable()) {
                window.toFront();
                return false;
            }
        }
        windows.clear();
        return true;
    }

    private void closeWindows() {
        for (JFrame window : windows.values()) {
            window.dispose();
        }
        windows.clear();
    }

    private void exit() {
        if (SwingSupport.confirm(this, "¿Salir de ProvStock?")) {
            System.exit(0);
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
        lblUser = new javax.swing.JLabel();
        pnlAccent = new javax.swing.JPanel();
        lblFigure = new javax.swing.JLabel();
        lblWelcome = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        lblShortcuts = new javax.swing.JLabel();
        lblLogo = new javax.swing.JLabel();
        pnlStatus = new javax.swing.JPanel();
        lblStatusUser = new javax.swing.JLabel();
        lblStatusDatabase = new javax.swing.JLabel();
        lblStatusAlerts = new javax.swing.JLabel();
        lblStatusDate = new javax.swing.JLabel();
        mnbMain = new javax.swing.JMenuBar();
        mnuProvStock = new javax.swing.JMenu();
        itmAbout = new javax.swing.JMenuItem();
        itmChangePassword = new javax.swing.JMenuItem();
        itmBackup = new javax.swing.JMenuItem();
        itmLogout = new javax.swing.JMenuItem();
        itmExit = new javax.swing.JMenuItem();
        mnuProducts = new javax.swing.JMenu();
        itmManageProducts = new javax.swing.JMenuItem();
        mnuCustomers = new javax.swing.JMenu();
        itmManageCustomers = new javax.swing.JMenuItem();
        mnuSales = new javax.swing.JMenu();
        itmRegisterSale = new javax.swing.JMenuItem();
        itmSalesHistory = new javax.swing.JMenuItem();
        itmVoidSale = new javax.swing.JMenuItem();
        itmVatRate = new javax.swing.JMenuItem();
        mnuInventory = new javax.swing.JMenu();
        itmInventory = new javax.swing.JMenuItem();
        itmStockAlerts = new javax.swing.JMenuItem();
        mnuPurchases = new javax.swing.JMenu();
        itmSuppliers = new javax.swing.JMenuItem();
        itmRegisterPurchase = new javax.swing.JMenuItem();
        itmPurchasesHistory = new javax.swing.JMenuItem();
        mnuReports = new javax.swing.JMenu();
        itmReports = new javax.swing.JMenuItem();
        mnuUsers = new javax.swing.JMenu();
        itmManageUsers = new javax.swing.JMenuItem();
        mnuHelp = new javax.swing.JMenu();
        itmHelp = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("ProvStock — Ventas e inventario · Prov&Tec");
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("ProvStock");

        lblUser.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblUser.setForeground(new java.awt.Color(196, 196, 196));
        lblUser.setText("Usuario:   ·  Rol:");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 400, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 540, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblUser, javax.swing.GroupLayout.PREFERRED_SIZE, 760, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 180, Short.MAX_VALUE))
        );
        pnlHeaderLayout.setVerticalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 26, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(38, 38, 38)
                .addComponent(lblUser, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 8, Short.MAX_VALUE))
        );

        pnlAccent.setBackground(new java.awt.Color(234, 88, 12));

        javax.swing.GroupLayout pnlAccentLayout = new javax.swing.GroupLayout(pnlAccent);
        pnlAccent.setLayout(pnlAccentLayout);
        pnlAccentLayout.setHorizontalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 960, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 3, Short.MAX_VALUE)
        );

        lblFigure.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblFigure.setForeground(new java.awt.Color(234, 88, 12));
        lblFigure.setText("fig. 02 · menú principal");

        lblWelcome.setFont(new java.awt.Font("Space Grotesk", 1, 28)); // NOI18N
        lblWelcome.setForeground(new java.awt.Color(17, 17, 17));
        lblWelcome.setText("Bienvenido/a");

        lblHint.setFont(new java.awt.Font("Inter", 0, 14)); // NOI18N
        lblHint.setForeground(new java.awt.Color(82, 82, 82));
        lblHint.setText("Use el menú de arriba para empezar.");

        lblShortcuts.setFont(new java.awt.Font("JetBrains Mono", 0, 12)); // NOI18N
        lblShortcuts.setForeground(new java.awt.Color(82, 82, 82));
        lblShortcuts.setText("<html>Ctrl+N  Registrar venta<br>Ctrl+P  Productos<br>Ctrl+Q  Salir</html>");

        lblLogo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblLogo.setText("");

        pnlStatus.setBackground(new java.awt.Color(255, 255, 255));
        lblStatusUser.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblStatusUser.setForeground(new java.awt.Color(82, 82, 82));
        lblStatusUser.setText("owner · Propietario");

        lblStatusDatabase.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblStatusDatabase.setForeground(new java.awt.Color(15, 118, 110));
        lblStatusDatabase.setText("● Conectado a MongoDB Atlas");

        lblStatusAlerts.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblStatusAlerts.setForeground(new java.awt.Color(202, 138, 4));
        lblStatusAlerts.setText("▲ 0 alertas de stock");

        lblStatusDate.setFont(new java.awt.Font("JetBrains Mono", 0, 12)); // NOI18N
        lblStatusDate.setForeground(new java.awt.Color(82, 82, 82));
        lblStatusDate.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblStatusDate.setText("03/12/2026");


        javax.swing.GroupLayout pnlStatusLayout = new javax.swing.GroupLayout(pnlStatus);
        pnlStatus.setLayout(pnlStatusLayout);
        pnlStatusLayout.setHorizontalGroup(
            pnlStatusLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlStatusLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblStatusUser, javax.swing.GroupLayout.PREFERRED_SIZE, 230, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 716, Short.MAX_VALUE))
            .addGroup(pnlStatusLayout.createSequentialGroup()
                .addGap(250, 250, 250)
                .addComponent(lblStatusDatabase, javax.swing.GroupLayout.PREFERRED_SIZE, 340, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 370, Short.MAX_VALUE))
            .addGroup(pnlStatusLayout.createSequentialGroup()
                .addGap(596, 596, 596)
                .addComponent(lblStatusAlerts, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 184, Short.MAX_VALUE))
            .addGroup(pnlStatusLayout.createSequentialGroup()
                .addGap(780, 780, 780)
                .addComponent(lblStatusDate, javax.swing.GroupLayout.PREFERRED_SIZE, 166, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
        );
        pnlStatusLayout.setVerticalGroup(
            pnlStatusLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlStatusLayout.createSequentialGroup()
                .addGap(5, 5, 5)
                .addComponent(lblStatusUser, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 5, Short.MAX_VALUE))
            .addGroup(pnlStatusLayout.createSequentialGroup()
                .addGap(5, 5, 5)
                .addComponent(lblStatusDatabase, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 5, Short.MAX_VALUE))
            .addGroup(pnlStatusLayout.createSequentialGroup()
                .addGap(5, 5, 5)
                .addComponent(lblStatusAlerts, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 5, Short.MAX_VALUE))
            .addGroup(pnlStatusLayout.createSequentialGroup()
                .addGap(5, 5, 5)
                .addComponent(lblStatusDate, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 5, Short.MAX_VALUE))
        );

        mnuProvStock.setText("ProvStock");

        itmAbout.setText("Acerca de");
        itmAbout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmAboutActionPerformed(evt);
            }
        });
        mnuProvStock.add(itmAbout);

        itmChangePassword.setText("Cambiar mi contraseña");
        itmChangePassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmChangePasswordActionPerformed(evt);
            }
        });
        mnuProvStock.add(itmChangePassword);

        itmBackup.setText("Crear copia de seguridad");
        itmBackup.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmBackupActionPerformed(evt);
            }
        });
        mnuProvStock.add(itmBackup);

        itmLogout.setText("Cerrar sesión");
        itmLogout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmLogoutActionPerformed(evt);
            }
        });
        mnuProvStock.add(itmLogout);

        itmExit.setText("Salir");
        itmExit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmExitActionPerformed(evt);
            }
        });
        mnuProvStock.add(itmExit);

        mnbMain.add(mnuProvStock);

        mnuProducts.setText("Productos");

        itmManageProducts.setText("Gestionar productos");
        itmManageProducts.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmProductsActionPerformed(evt);
            }
        });
        mnuProducts.add(itmManageProducts);

        mnbMain.add(mnuProducts);

        mnuCustomers.setText("Clientes");

        itmManageCustomers.setText("Gestionar clientes");
        itmManageCustomers.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmManageCustomersActionPerformed(evt);
            }
        });
        mnuCustomers.add(itmManageCustomers);

        mnbMain.add(mnuCustomers);

        mnuSales.setText("Ventas");

        itmRegisterSale.setText("Registrar venta");
        itmRegisterSale.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmRegisterSaleActionPerformed(evt);
            }
        });
        mnuSales.add(itmRegisterSale);

        itmSalesHistory.setText("Historial de ventas");
        itmSalesHistory.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmSalesHistoryActionPerformed(evt);
            }
        });
        mnuSales.add(itmSalesHistory);

        itmVoidSale.setText("Anular venta");
        itmVoidSale.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmVoidSaleActionPerformed(evt);
            }
        });
        mnuSales.add(itmVoidSale);

        itmVatRate.setText("Actualizar tasa de IVA");
        itmVatRate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmVatRateActionPerformed(evt);
            }
        });
        mnuSales.add(itmVatRate);

        mnbMain.add(mnuSales);

        mnuInventory.setText("Inventario");

        itmInventory.setText("Consultar inventario");
        itmInventory.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmInventoryActionPerformed(evt);
            }
        });
        mnuInventory.add(itmInventory);

        itmStockAlerts.setText("Alertas de stock");
        itmStockAlerts.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmStockAlertsActionPerformed(evt);
            }
        });
        mnuInventory.add(itmStockAlerts);

        mnbMain.add(mnuInventory);

        mnuPurchases.setText("Compras");

        itmSuppliers.setText("Gestionar proveedores");
        itmSuppliers.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmSuppliersActionPerformed(evt);
            }
        });
        mnuPurchases.add(itmSuppliers);

        itmRegisterPurchase.setText("Registrar compra");
        itmRegisterPurchase.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmRegisterPurchaseActionPerformed(evt);
            }
        });
        mnuPurchases.add(itmRegisterPurchase);

        itmPurchasesHistory.setText("Historial de compras");
        itmPurchasesHistory.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmPurchasesHistoryActionPerformed(evt);
            }
        });
        mnuPurchases.add(itmPurchasesHistory);

        mnbMain.add(mnuPurchases);

        mnuReports.setText("Reportes");

        itmReports.setText("Generar reportes");
        itmReports.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmReportsActionPerformed(evt);
            }
        });
        mnuReports.add(itmReports);

        mnbMain.add(mnuReports);

        mnuUsers.setText("Usuarios");

        itmManageUsers.setText("Gestionar usuarios");
        itmManageUsers.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmManageUsersActionPerformed(evt);
            }
        });
        mnuUsers.add(itmManageUsers);

        mnbMain.add(mnuUsers);

        mnuHelp.setText("Ayuda");

        itmHelp.setText("Usuarios y permisos");
        itmHelp.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                itmHelpActionPerformed(evt);
            }
        });
        mnuHelp.add(itmHelp);

        mnbMain.add(mnuHelp);

        setJMenuBar(mnbMain);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 960, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 960, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(40, 40, 40)
                .addComponent(lblFigure, javax.swing.GroupLayout.PREFERRED_SIZE, 400, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 520, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(40, 40, 40)
                .addComponent(lblWelcome, javax.swing.GroupLayout.PREFERRED_SIZE, 560, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 360, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(40, 40, 40)
                .addComponent(lblHint, javax.swing.GroupLayout.PREFERRED_SIZE, 560, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 360, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(40, 40, 40)
                .addComponent(lblShortcuts, javax.swing.GroupLayout.PREFERRED_SIZE, 560, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 360, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(640, 640, 640)
                .addComponent(lblLogo, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 60, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 960, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 496, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(64, 64, 64)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 3, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 493, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(120, 120, 120)
                .addComponent(lblFigure, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 422, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(140, 140, 140)
                .addComponent(lblWelcome, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 380, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(186, 186, 186)
                .addComponent(lblHint, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 352, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(220, 220, 220)
                .addComponent(lblShortcuts, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 210, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(130, 130, 130)
                .addComponent(lblLogo, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 170, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(532, 532, 532)
                .addComponent(pnlStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        exit();
    }//GEN-LAST:event_formWindowClosing

    private void itmProductsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmProductsActionPerformed
        openWindow("products", () -> new FrmProducts(context));
    }//GEN-LAST:event_itmProductsActionPerformed

    private void itmRegisterSaleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmRegisterSaleActionPerformed
        openWindow("sale", () -> new FrmSale(context));
    }//GEN-LAST:event_itmRegisterSaleActionPerformed

    private void itmReportsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmReportsActionPerformed
        openWindow("reports", () -> new FrmReports(context));
    }//GEN-LAST:event_itmReportsActionPerformed

    private void itmChangePasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmChangePasswordActionPerformed
        openWindow("password", () -> new FrmChangePassword(context));
    }//GEN-LAST:event_itmChangePasswordActionPerformed

    private void itmManageCustomersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmManageCustomersActionPerformed
        openWindow("customers", () -> new FrmCustomers(context));
    }//GEN-LAST:event_itmManageCustomersActionPerformed

    private void itmManageUsersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmManageUsersActionPerformed
        openWindow("users", () -> new FrmUsers(context));
    }//GEN-LAST:event_itmManageUsersActionPerformed

    private void itmInventoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmInventoryActionPerformed
        openWindow("inventory", () -> new FrmInventory(context));
    }//GEN-LAST:event_itmInventoryActionPerformed

    private void itmStockAlertsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmStockAlertsActionPerformed
        openStockAlerts();
    }//GEN-LAST:event_itmStockAlertsActionPerformed

    private void itmSuppliersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmSuppliersActionPerformed
        openWindow("suppliers", () -> new FrmSuppliers(context));
    }//GEN-LAST:event_itmSuppliersActionPerformed

    private void itmSalesHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmSalesHistoryActionPerformed
        openWindow("history", () -> new FrmSalesHistory(context, false));
    }//GEN-LAST:event_itmSalesHistoryActionPerformed

    private void itmVoidSaleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmVoidSaleActionPerformed
        openWindow("void", () -> new FrmSalesHistory(context, true));
    }//GEN-LAST:event_itmVoidSaleActionPerformed

    private void itmRegisterPurchaseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmRegisterPurchaseActionPerformed
        openWindow("purchase", () -> new FrmPurchase(context));
    }//GEN-LAST:event_itmRegisterPurchaseActionPerformed

    private void itmPurchasesHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmPurchasesHistoryActionPerformed
        openWindow("purchases", () -> new FrmPurchasesHistory(context));
    }//GEN-LAST:event_itmPurchasesHistoryActionPerformed

    private void itmAboutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmAboutActionPerformed
        JLabel lblAbout = new JLabel("<html><h2>ProvStock v" + SwingSupport.VERSION + "</h2>"
                + "Sistema de ventas e inventario de Prov&amp;Tec Materiales Eléctricos.<br><br>"
                + "<b>ByteWorks</b> - Universidad de las Fuerzas Armadas ESPE<br>"
                + "Pachacama Andres · Parra Carlos · Paucar Matias<br><br>"
                + "Datos: " + context.getFileManager().getStorageName() + "<br>"
                + "Contraseñas: hash PBKDF2 con salt</html>", new CubeIcon(Cube3D.mainCube(), 56), SwingConstants.LEFT);
        lblAbout.setIconTextGap(16);
        JOptionPane.showMessageDialog(this, lblAbout, "Acerca de ProvStock", JOptionPane.PLAIN_MESSAGE);
    }//GEN-LAST:event_itmAboutActionPerformed

    private void itmBackupActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmBackupActionPerformed
        //NFR-07: the owner can make a backup of the JSON files at any moment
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
    }//GEN-LAST:event_itmBackupActionPerformed

    private void itmVatRateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmVatRateActionPerformed
        //UC-10 Update VAT rate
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
                context.getFileManager().runAndSave(() -> context.getSalesManager().updateVatRate(newRate));
                SwingSupport.showInfo(this, "Tasa de IVA actualizada a "
                        + TextFormat.percent(context.getSalesManager().getVatRate()) + ".");
            }
        });
    }//GEN-LAST:event_itmVatRateActionPerformed

    private void itmHelpActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmHelpActionPerformed
        User user = accessManager.getCurrentUser();
        StringBuilder text = new StringBuilder("Rol: " + user.getRole().getLabel() + "\n\nPermisos:\n");
        for (String permission : user.getRole().getPermissions()) {
            text.append("  • ").append(permission).append("\n");
        }
        SwingSupport.showInfo(this, text.toString());
    }//GEN-LAST:event_itmHelpActionPerformed

    private void itmLogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmLogoutActionPerformed
        if (SwingSupport.confirm(this, "¿Cerrar sesión?")) {
            closeWindows();
            accessManager.logout();
            FrmLogin frmLogin = new FrmLogin(context);
            this.dispose();
            frmLogin.setVisible(true);
        }
    }//GEN-LAST:event_itmLogoutActionPerformed

    private void itmExitActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_itmExitActionPerformed
        exit();
    }//GEN-LAST:event_itmExitActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JMenuItem itmAbout;
    private javax.swing.JMenuItem itmBackup;
    private javax.swing.JMenuItem itmChangePassword;
    private javax.swing.JMenuItem itmExit;
    private javax.swing.JMenuItem itmHelp;
    private javax.swing.JMenuItem itmInventory;
    private javax.swing.JMenuItem itmLogout;
    private javax.swing.JMenuItem itmManageCustomers;
    private javax.swing.JMenuItem itmManageProducts;
    private javax.swing.JMenuItem itmManageUsers;
    private javax.swing.JMenuItem itmPurchasesHistory;
    private javax.swing.JMenuItem itmRegisterPurchase;
    private javax.swing.JMenuItem itmRegisterSale;
    private javax.swing.JMenuItem itmReports;
    private javax.swing.JMenuItem itmSalesHistory;
    private javax.swing.JMenuItem itmStockAlerts;
    private javax.swing.JMenuItem itmSuppliers;
    private javax.swing.JMenuItem itmVatRate;
    private javax.swing.JMenuItem itmVoidSale;
    private javax.swing.JLabel lblFigure;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblLogo;
    private javax.swing.JLabel lblShortcuts;
    private javax.swing.JLabel lblStatusAlerts;
    private javax.swing.JLabel lblStatusDatabase;
    private javax.swing.JLabel lblStatusDate;
    private javax.swing.JLabel lblStatusUser;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUser;
    private javax.swing.JLabel lblWelcome;
    private javax.swing.JMenuBar mnbMain;
    private javax.swing.JMenu mnuCustomers;
    private javax.swing.JMenu mnuHelp;
    private javax.swing.JMenu mnuInventory;
    private javax.swing.JMenu mnuProducts;
    private javax.swing.JMenu mnuProvStock;
    private javax.swing.JMenu mnuPurchases;
    private javax.swing.JMenu mnuReports;
    private javax.swing.JMenu mnuSales;
    private javax.swing.JMenu mnuUsers;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlStatus;
    // End of variables declaration//GEN-END:variables
}
