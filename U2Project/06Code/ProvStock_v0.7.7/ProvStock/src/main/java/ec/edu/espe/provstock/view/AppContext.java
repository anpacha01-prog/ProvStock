package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.CustomerManager;
import ec.edu.espe.provstock.controller.Inventory;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.controller.PurchasingManager;
import ec.edu.espe.provstock.controller.ReportGenerator;
import ec.edu.espe.provstock.controller.SalesManager;
import ec.edu.espe.provstock.controller.StockMonitor;
import ec.edu.espe.provstock.persistence.BackupManager;
import ec.edu.espe.provstock.persistence.DatabaseConfig;
import ec.edu.espe.provstock.persistence.FileManager;
import ec.edu.espe.provstock.persistence.LoginHistoryRepository;
import ec.edu.espe.provstock.persistence.MongoDbStore;
import ec.edu.espe.provstock.persistence.ProductRepository;
import java.io.IOException;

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
        MongoDbStore database = new MongoDbStore(config);
        fileManager.useDatabase(database);
        productRepository = new ProductRepository(database);
        loginHistory = new LoginHistoryRepository(database);
        Runtime.getRuntime().addShutdownHook(new Thread(database::close));
        return "Conectado a " + database.getName() + ".";
    }

    /**
     * Saves the login attempt in the collection loginHistory of MongoDB. Without a database
     * connection it does nothing.
     *
     * @param username the user name that was written
     * @param correct true if the user and the password were right
     */
    public void recordLogin(String username, boolean correct) {
        if (loginHistory != null) {
            loginHistory.record(username, correct ? accessManager.getCurrentUser() : null);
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
