package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.CustomerManager;
import ec.edu.espe.provstock.controller.IdGenerator;
import ec.edu.espe.provstock.controller.Inventory;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.controller.PurchasingManager;
import ec.edu.espe.provstock.controller.ReportGenerator;
import ec.edu.espe.provstock.controller.SalesManager;
import ec.edu.espe.provstock.controller.StockMonitor;
import ec.edu.espe.provstock.model.LoginAttempt;
import ec.edu.espe.provstock.persistence.BackupManager;
import ec.edu.espe.provstock.persistence.DatabaseConfig;
import ec.edu.espe.provstock.persistence.FileManager;
import ec.edu.espe.provstock.persistence.LoginHistoryRepository;
import ec.edu.espe.provstock.persistence.MongoDbStore;
import ec.edu.espe.provstock.persistence.MongoIdGenerator;
import ec.edu.espe.provstock.persistence.ProductRepository;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates the control classes once and gives them to the menus, so each menu
 * receives one object instead of a long list of parameters. It also connects the program
 * to the MongoDB Atlas database (connectToDatabase()).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class AppContext {

    private final InputReader input = new InputReader();
    private final AccessManager accessManager = new AccessManager();
    private final ProductCatalog productCatalog = new ProductCatalog(accessManager);
    private final StockMonitor stockMonitor = new StockMonitor(productCatalog);
    private final Inventory inventory = new Inventory(stockMonitor, productCatalog);
    private final CustomerManager customerManager = new CustomerManager(accessManager);
    private final SalesManager salesManager = new SalesManager(inventory, customerManager, accessManager);
    private final PurchasingManager purchasingManager = new PurchasingManager(inventory, accessManager);
    private final FileManager fileManager = new FileManager(accessManager, customerManager, productCatalog,
            inventory, salesManager, purchasingManager);
    private final ReportGenerator reportGenerator = new ReportGenerator(salesManager, purchasingManager,
            productCatalog, accessManager);
    private final BackupManager backupManager = new BackupManager();
    //null while the program works only with the JSON files
    private ProductRepository productRepository;
    //null while the program works only with the JSON files
    private LoginHistoryRepository loginHistory;
    //what each open window does when the data was read again
    private final List<Runnable> restoreActions = new ArrayList<>();

    public AppContext() {
        fileManager.setRestoreAction(() -> new ArrayList<>(restoreActions).forEach(Runnable::run));
    }

    /**
     * Connects to MongoDB Atlas with the data of config.properties. From then on the data is
     * read from the database and the JSON files are its backup. The connection is closed when
     * the program ends.
     *
     * @return the message for the user
     * @throws IOException if config.properties is missing or the database can not be reached
     */
    public String connectToDatabase() throws IOException {
        DatabaseConfig config = DatabaseConfig.load();
        return useDatabase(new MongoDbStore(config));
    }

    String useDatabase(MongoDbStore database) {
        fileManager.useDatabase(database);
        productRepository = new ProductRepository(database);
        loginHistory = new LoginHistoryRepository(database);
        useIdGenerator(new MongoIdGenerator(database));
        Runtime.getRuntime().addShutdownHook(new Thread(database::close));
        for (String warning : database.getWarnings()) {
            System.err.println("MongoDB: " + warning);
        }
        return "Conectado a " + database.getName() + "."
                + (database.getWarnings().isEmpty() ? "" : " Aviso: hay datos repetidos en la base.");
    }

    /**
     * With the database, all the new numbers come from it, so two computers never repeat one.
     */
    private void useIdGenerator(IdGenerator idGenerator) {
        accessManager.setIdGenerator(idGenerator);
        customerManager.setIdGenerator(idGenerator);
        productCatalog.setIdGenerator(idGenerator);
        inventory.setIdGenerator(idGenerator);
        salesManager.setIdGenerator(idGenerator);
        purchasingManager.setIdGenerator(idGenerator);
    }

    /**
     * When a change could not be saved, all the data is read again and the objects are new; the
     * window must look for the ones it shows. The action is forgotten when the window closes.
     */
    public void onRestore(Window window, Runnable action) {
        restoreActions.add(action);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent evt) {
                restoreActions.remove(action);
            }
        });
    }

    /**
     * UC-01 Log in. The account is read again from the database first (another computer could
     * have locked it or changed its password), the attempt is saved in loginHistory, and the
     * count of wrong passwords is saved with the user.
     */
    public boolean login(String username, String password) {
        fileManager.refreshUsers();
        boolean correct = accessManager.login(username, password);
        if (loginHistory != null) {
            loginHistory.record(new LoginAttempt(username, correct ? accessManager.getCurrentUser() : null,
                    workstationName()));
        }
        try {
            fileManager.saveAll();
        } catch (UncheckedIOException e) {
            //the login does not fail because of this; the next change tries to save again
            System.err.println("login: " + e.getMessage());
        }
        return correct;
    }

    private static String workstationName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "unknown";
        }
    }

    /**
     * @return the history of logins on MongoDB, or null if there is no connection
     */
    public LoginHistoryRepository getLoginHistory() {
        return loginHistory;
    }

    public boolean isDatabaseConnected() {
        return productRepository != null;
    }

    /**
     * @return the CRUD of products on MongoDB, or null if there is no connection
     */
    public ProductRepository getProductRepository() {
        return productRepository;
    }

    public InputReader getInput() {
        return input;
    }

    public ProductCatalog getProductCatalog() {
        return productCatalog;
    }

    public StockMonitor getStockMonitor() {
        return stockMonitor;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public AccessManager getAccessManager() {
        return accessManager;
    }

    public CustomerManager getCustomerManager() {
        return customerManager;
    }

    public SalesManager getSalesManager() {
        return salesManager;
    }

    public PurchasingManager getPurchasingManager() {
        return purchasingManager;
    }

    public FileManager getFileManager() {
        return fileManager;
    }

    public ReportGenerator getReportGenerator() {
        return reportGenerator;
    }

    public BackupManager getBackupManager() {
        return backupManager;
    }
}
