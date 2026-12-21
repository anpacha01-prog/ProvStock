package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.StockMonitor;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.User;
import ec.edu.espe.provstock.persistence.BackupManager;
import ec.edu.espe.provstock.persistence.FileManager;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;

/**
 * Console application of ProvStock: Prov&Tec sales and inventory system.
 * It loads the data, logs the user in (UC-01) and opens the main menu.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProvStockApp {

    private final AppContext context = new AppContext();
    private final ConsoleHelper console = new ConsoleHelper(context);
    private final MainMenu mainMenu = new MainMenu(context, console);
    private final UserMenu users = new UserMenu(context, console);

    public static void main(String[] args) {
        ProvStockApp app = new ProvStockApp();
        if (app.loadData()) {
            app.printWelcome();
            app.run();
        }
    }

    public ProvStockApp() {
        addMainMenuOptions();
    }

    /**
     * The order of the options is the order in which they appear in the main menu.
     */
    private void addMainMenuOptions() {
        ProductMenu products = new ProductMenu(context, console);
        CustomerMenu customers = new CustomerMenu(context, console);
        SalesMenu sales = new SalesMenu(context, console, customers);
        InventoryMenu inventory = new InventoryMenu(context, console);
        PurchaseMenu purchases = new PurchaseMenu(context, console);

        mainMenu.addOption(Role.VIEW_PRODUCTS, "Buscar productos", products::searchProducts);
        mainMenu.addOption(Role.MANAGE_CUSTOMERS, "Gestionar clientes", customers::manageCustomers);
        mainMenu.addOption(Role.REGISTER_SALE, "Registrar venta", sales::registerSale);
        //OI-06: the salesperson can void his or her own sales of the day; SalesManager checks the limits
        mainMenu.addOption(Role.REGISTER_SALE, "Anular venta", sales::voidSale);
        mainMenu.addOption(Role.VIEW_SALES_HISTORY, "Historial de ventas", sales::salesHistory);
        mainMenu.addOption(Role.UPDATE_VAT_RATE, "Actualizar tasa de IVA", sales::updateVatRate);
        mainMenu.addOption(Role.MANAGE_PRODUCTS, "Gestionar productos", products::manageProducts);
        mainMenu.addOption(Role.VIEW_INVENTORY, "Consultar inventario", inventory::viewInventory);
        mainMenu.addOption(Role.ADJUST_STOCK, "Ajustar stock", inventory::adjustStock);
        mainMenu.addOption(Role.MANAGE_SUPPLIERS, "Gestionar proveedores", purchases::manageSuppliers);
        mainMenu.addOption(Role.REGISTER_PURCHASE, "Registrar compra", purchases::registerPurchase);
        mainMenu.addOption(Role.REGISTER_PURCHASE, "Historial de compras", purchases::purchasesHistory);
        mainMenu.addOption(Role.RECEIVE_ALERTS, "Alertas de stock", inventory::stockAlerts);
        mainMenu.addOption(Role.GENERATE_REPORTS, "Generar reportes", new ReportMenu(context, console)::generateReports);
        mainMenu.addOption(Role.MANAGE_USERS, "Gestionar usuarios", users::manageUsers);
        mainMenu.addOption(Role.CREATE_BACKUP, "Crear copia de seguridad", this::createBackup);
        mainMenu.addOption(null, "Cambiar mi contraseña", users::changePassword);
    }

    /**
     * Connects to MongoDB Atlas and loads the data (or the JSON files if there is no connection).
     * On the first run the sample data is created and saved.
     *
     * @return false if the data has an error (it is not overwritten, so no data is lost)
     */
    private boolean loadData() {
        connectToDatabase();
        FileManager fileManager = context.getFileManager();
        try {
            if (!fileManager.hasSavedData()) {
                new SampleData(context).load();
                fileManager.saveAll();
                System.out.println("Primera ejecución: se crearon los datos de prueba en "
                        + fileManager.getStorageName() + ".");
                printTestUsers();
                return true;
            }
            fileManager.loadAll();
            if (context.isDatabaseConnected()) {
                //the JSON files get the same data as the database (backup)
                fileManager.saveAll();
            }
            System.out.println("Datos cargados desde " + fileManager.getStorageName() + ".");
        } catch (UncheckedIOException e) {
            System.out.println("Error al leer los datos: " + e.getMessage());
            System.out.println("Revise los archivos de la carpeta \"" + FileManager.DATA_FOLDER
                    + "\" o copie los de la última copia de la carpeta \"" + BackupManager.BACKUP_FOLDER + "\".");
            return false;
        }
        //NFR-07: automatic backup every time the program starts, only after the data was read without errors
        backup("Copia de seguridad automática");
        return true;
    }

    private void connectToDatabase() {
        try {
            System.out.println(context.connectToDatabase());
        } catch (IOException e) {
            System.out.println("No se pudo usar la base de datos: " + e.getMessage());
            System.out.println("Se usarán los archivos JSON de la carpeta \"" + FileManager.DATA_FOLDER
                    + "\" (respaldo).");
        }
    }

    /**
     * NFR-07, Acta Nº 01 observation 2: option of the owner to make a backup at any moment.
     */
    private void createBackup() {
        context.getAccessManager().requirePermission(Role.CREATE_BACKUP);
        backup("Copia de seguridad");
    }

    private void backup(String title) {
        try {
            Path folder = context.getBackupManager().createBackup();
            System.out.println(title + " creada en: " + folder.toAbsolutePath()
                    + " (se guardan las últimas " + BackupManager.MAXIMUM_BACKUPS + ").");
        } catch (IOException e) {
            System.out.println("Aviso: no se pudo crear la copia de seguridad: " + e.getMessage());
        }
    }

    private void printWelcome() {
        System.out.println("==============================================");
        System.out.println("   ProvStock - Prov&Tec Materiales Eléctricos");
        System.out.println("   ByteWorks, ESPE");
        System.out.println("==============================================");
    }

    /**
     * CC-10: the initial passwords are shown only on the first run, when the sample data is
     * created. They work only for the first login: the program asks for a new one.
     */
    private void printTestUsers() {
        System.out.println("Usuarios iniciales (el programa pide otra contraseña en el primer ingreso):");
        System.out.println("  owner     / " + AccessManager.DEFAULT_OWNER_PASSWORD + "  (Propietario)");
        System.out.println("  vendedor  / " + AccessManager.DEFAULT_SALESPERSON_PASSWORD + "  (Vendedor)");
        System.out.println("  bodeguero / " + AccessManager.DEFAULT_WAREHOUSE_CLERK_PASSWORD + "  (Bodeguero)");
    }

    private void run() {
        int option;
        do {
            System.out.println("\n----------- INICIO -----------");
            System.out.println("1. Iniciar sesión");
            System.out.println("0. Salir");
            option = context.getInput().readInt("Elija una opción: ");
            switch (option) {
                case 1 -> {
                    if (login()) {
                        mainMenu.show();
                    }
                }
                case 0 -> System.out.println("¡Hasta pronto!");
                default -> console.showInvalidOption();
            }
        } while (option != 0);
    }

    // =====================================================================
    // UC-01 Log in
    // =====================================================================
    private boolean login() {
        String username = context.getInput().readText("Usuario: ");
        String password = context.getInput().readPassword("Contraseña: ");
        AccessManager accessManager = context.getAccessManager();
        if (!context.login(username, password)) {
            System.out.println(accessManager.isLocked(username)
                    ? "La cuenta está bloqueada hasta las "
                    + TextFormat.time(accessManager.findUser(username).getLockedUntil()) + " por "
                    + AccessManager.MAXIMUM_ATTEMPTS + " contraseñas incorrectas."
                    : "Usuario o contraseña incorrectos, o la cuenta está inactiva.");
            return false;
        }
        User user = accessManager.getCurrentUser();
        if (user.isPasswordChangeRequired()) {
            System.out.println("Su contraseña es la inicial: escriba una nueva para continuar.");
            console.runSafely(users::changePassword);
            if (user.isPasswordChangeRequired()) {
                accessManager.logout();
                return false;
            }
        }
        System.out.println("\nBienvenido/a, " + user.getFullName() + " (" + user.getRole().getLabel() + ")");
        warnLowStockAtLogin();
        return true;
    }

    /**
     * FR-08.1: the minimum stock is checked when a user that receives alerts logs in.
     */
    private void warnLowStockAtLogin() {
        StockMonitor stockMonitor = context.getStockMonitor();
        if (context.getAccessManager().checkPermission(Role.RECEIVE_ALERTS) && stockMonitor.countAlerts() > 0) {
            System.out.println("¡ATENCIÓN! Hay " + stockMonitor.countAlerts() + " producto(s) con stock bajo. "
                    + "Revise la opción \"Alertas de stock\".");
        }
    }
}
