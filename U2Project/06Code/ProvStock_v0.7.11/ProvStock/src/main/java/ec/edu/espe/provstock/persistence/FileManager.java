package ec.edu.espe.provstock.persistence;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.CustomerManager;
import ec.edu.espe.provstock.controller.Inventory;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.controller.PurchasingManager;
import ec.edu.espe.provstock.controller.SalesManager;
import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.IdentificationType;
import ec.edu.espe.provstock.model.MovementType;
import ec.edu.espe.provstock.model.PaymentMethod;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseDetail;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.RoleName;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleDetail;
import ec.edu.espe.provstock.model.SaleStatus;
import ec.edu.espe.provstock.model.Settings;
import ec.edu.espe.provstock.model.StockMovement;
import ec.edu.espe.provstock.model.Supplier;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import ec.edu.espe.provstock.model.User;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Persistence: saves and reads the data of ProvStock, ONE SET OF DATA PER CLASS of the model
 * (User, Role, Customer, Product, Supplier, Sale, SaleDetail, Purchase, PurchaseDetail,
 * StockMovement and Settings). The login attempts are saved by LoginHistoryRepository.
 *
 * Since version 0.7.2 the data is in the MongoDB Atlas database (MongoDbStore) and the JSON files
 * of the "data" folder (JsonFileStore) are its backup. Since version 0.7.8 every change is made
 * with runAndSave(): the database saves all of it in one transaction or nothing, the JSON files
 * are written after that, and if the change could not be saved it is also undone in memory.
 * If there is no connection when the program starts, it can work only with the JSON files.
 *
 * Every set of data is a JSON array with one object per record (a document in MongoDB). The relations are saved with
 * the key of the other object (role name, username, identification number, product code,
 * RUC, sale or purchase number), like a foreign key in a database.
 *
 * The JSON is written and read with the Gson library (com.google.gson).
 * The permissions written in role.json are only informative: the roles are fixed in
 * AccessManager (FR-01.1), so editing the file can not give more permissions.
 *
 * The stock of the products is NOT saved: it is rebuilt from the saved stock movements,
 * so it is always equal to the sum of its movements (FR-03.3, N4).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FileManager {

    public static final String DATA_FOLDER = JsonFileStore.DATA_FOLDER;

    private static final String USER = "user.json";
    private static final String ROLE = "role.json";
    private static final String CUSTOMER = "customer.json";
    private static final String PRODUCT = "product.json";
    private static final String SUPPLIER = "supplier.json";
    private static final String SALE = "sale.json";
    private static final String SALE_DETAIL = "saleDetail.json";
    private static final String PURCHASE = "purchase.json";
    private static final String PURCHASE_DETAIL = "purchaseDetail.json";
    private static final String STOCK_MOVEMENT = "stockMovement.json";
    private static final String SETTINGS = "settings.json";

    private final JsonFileStore jsonFiles;
    //where the data is read and written: the database, or the JSON files if there is no connection
    private DataStore store;
    //the JSON files, when the data is in the database
    private DataStore backup;
    //where loadAll() reads: the database, or the JSON files to undo a change without connection
    private DataStore source;
    //what to do after the data was read again (the windows show the current data)
    private Runnable restoreAction = () -> { };

    //associations: the control classes whose data is saved
    private final AccessManager accessManager;
    private final CustomerManager customerManager;
    private final ProductCatalog productCatalog;
    private final Inventory inventory;
    private final SalesManager salesManager;
    private final PurchasingManager purchasingManager;

    public FileManager(AccessManager accessManager, CustomerManager customerManager, ProductCatalog productCatalog,
            Inventory inventory, SalesManager salesManager, PurchasingManager purchasingManager) {
        this(accessManager, customerManager, productCatalog, inventory, salesManager, purchasingManager,
                new JsonFileStore());
    }

    /**
     * The folder of the JSON files can be changed, so the class can be tested without touching
     * the real data.
     */
    public FileManager(AccessManager accessManager, CustomerManager customerManager, ProductCatalog productCatalog,
            Inventory inventory, SalesManager salesManager, PurchasingManager purchasingManager,
            JsonFileStore jsonFiles) {
        this.jsonFiles = jsonFiles;
        this.store = jsonFiles;
        this.source = jsonFiles;
        this.accessManager = accessManager;
        this.customerManager = customerManager;
        this.productCatalog = productCatalog;
        this.inventory = inventory;
        this.salesManager = salesManager;
        this.purchasingManager = purchasingManager;
    }

    /**
     * From now on the data is read from the database, and every save also writes the JSON files
     * as a backup.
     */
    public void useDatabase(DataStore database) {
        this.store = database;
        this.source = database;
        this.backup = jsonFiles;
    }

    /**
     * @param action what to do when a change was undone and all the objects were read again
     */
    public void setRestoreAction(Runnable action) {
        this.restoreAction = Objects.requireNonNull(action);
    }

    public boolean isUsingDatabase() {
        return backup != null;
    }

    /**
     * @return where the data is, for the messages (MongoDB Atlas or the JSON files)
     */
    public String getStorageName() {
        return store.getName();
    }

    /**
     * @return true if the data was saved before (there are users)
     */
    public boolean hasSavedData() {
        try {
            return store.exists(USER);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudieron leer los datos: " + e.getMessage(), e);
        }
    }

    /**
     * Runs a change and saves it (CC-14). There are only two results: the change was made and
     * saved, or nothing changed (in the database and in memory) and there is an exception.
     *
     * @throws UncheckedIOException if the change could not be saved
     */
    public void runAndSave(Runnable change) {
        try {
            store.begin();
        } catch (IOException e) {
            throw new UncheckedIOException("No se guardó el cambio: " + e.getMessage(), e);
        }
        Map<String, JsonElement> data;
        try {
            change.run();
            data = collectData();
            for (Map.Entry<String, JsonElement> entry : data.entrySet()) {
                store.write(entry.getKey(), entry.getValue());
            }
            store.commit();
        } catch (IllegalArgumentException | IllegalStateException | SecurityException | NoSuchElementException e) {
            //a rule was broken: these are checked before anything changes, so there is nothing to undo
            store.rollback();
            throw e;
        } catch (UncheckedIOException e) {
            throw undo(e.getCause());
        } catch (IOException e) {
            throw undo(e);
        } catch (RuntimeException e) {
            throw undo(new IOException("error inesperado (" + e.getClass().getSimpleName() + "): " + e.getMessage(), e));
        }
        writeBackup(data);
    }

    /**
     * Saves the current data (only what changed is written).
     */
    public void saveAll() {
        runAndSave(() -> { });
    }

    /**
     * Cancels the transaction and reads again the last saved data, so the change is not in
     * memory either. If another computer changed the data, it is read from the database; if the
     * connection failed, from the JSON files, which have the last data that was saved here.
     */
    private UncheckedIOException undo(IOException problem) {
        store.rollback();
        String message = "No se guardó el cambio: " + problem.getMessage() + ".";
        source = problem instanceof StaleDataException || backup == null ? store : backup;
        try {
            restoreAll(readAllFiles());
        } catch (IOException | RuntimeException e) {
            message += " Cierre el programa y vuelva a abrirlo antes de continuar.";
            System.err.println("undo: " + e.getMessage());
        } finally {
            source = store;
        }
        restoreAction.run();
        return new UncheckedIOException(message, problem);
    }

    /**
     * The JSON files are written only after the database confirmed the change. If they fail, the
     * data is already safe in the database, so the program continues.
     */
    private void writeBackup(Map<String, JsonElement> data) {
        if (backup == null) {
            return;
        }
        try {
            for (Map.Entry<String, JsonElement> entry : data.entrySet()) {
                backup.write(entry.getKey(), entry.getValue());
            }
        } catch (IOException e) {
            System.err.println("Respaldo JSON: " + e.getMessage());
        }
    }

    /**
     * Reads the users again before a login, so a password, a lock or an account changed in
     * another computer is known here. Without connection it does nothing.
     */
    public void refreshUsers() {
        if (!isUsingDatabase()) {
            return;
        }
        try {
            Map<String, Role> roles = new LinkedHashMap<>();
            for (Role role : accessManager.getRoles()) {
                roles.put(role.getName().name(), role);
            }
            accessManager.mergeUsers(new ArrayList<>(loadUsers(roles).values()));
        } catch (IOException e) {
            System.err.println("Usuarios: " + e.getMessage());
        }
    }

    /**
     * Reads all the data. The order matters: first the objects that others point to
     * (roles, users, customers, products, suppliers), then sales and purchases with their
     * details, and at the end the stock movements, which rebuild the stock.
     */
    public void loadAll() {
        try {
            restoreAll(readAllFiles());
        } catch (IOException e) {
            //E22: the message says the file, the record and the field that is wrong
            throw new UncheckedIOException("No se pudieron leer los datos: " + e.getMessage(), e);
        } catch (IllegalArgumentException | IllegalStateException e) {
            //the data of the files breaks a rule of the model (for example, a stock that would be negative)
            throw new UncheckedIOException("Los datos guardados no son coherentes: " + e.getMessage(),
                    new IOException(e));
        }
    }

    private LoadedData readAllFiles() throws IOException {
        LoadedData data = new LoadedData();
        data.roles = loadRoles();
        data.users = loadUsers(data.roles);
        data.customers = loadCustomers();
        data.products = loadProducts();
        data.suppliers = loadSuppliers();
        data.sales = loadSales(data);
        data.purchases = loadPurchases(data);
        data.movements = loadStockMovements(data);
        return data;
    }

    private void restoreAll(LoadedData data) throws IOException {
        accessManager.restoreUsers(new ArrayList<>(data.users.values()));
        customerManager.restoreCustomers(new ArrayList<>(data.customers.values()));
        productCatalog.restoreProducts(new ArrayList<>(data.products.values()));
        purchasingManager.restoreData(new ArrayList<>(data.suppliers.values()),
                new ArrayList<>(data.purchases.values()));
        salesManager.restoreData(new ArrayList<>(data.sales.values()), loadSettings());
        inventory.restoreMovements(data.movements);
    }

    /**
     * The objects read from the files, kept by their key so the relationships can be rebuilt.
     */
    private static class LoadedData {

        private Map<String, Role> roles;
        private Map<String, User> users;
        private Map<String, Customer> customers;
        private Map<String, Product> products;
        private Map<String, Supplier> suppliers;
        private Map<Integer, Sale> sales;
        private Map<Integer, Purchase> purchases;
        private List<StockMovement> movements;
    }

    // =====================================================================
    // Save: every object becomes a JsonObject, every list a JsonArray
    // =====================================================================
    /**
     * All the data as JSON, by the name of its file (the same name as its collection).
     */
    private Map<String, JsonElement> collectData() {
        Map<String, JsonElement> data = new LinkedHashMap<>();
        data.put(ROLE, rolesToJson());
        data.put(USER, usersToJson());
        data.put(CUSTOMER, customersToJson());
        data.put(PRODUCT, productsToJson());
        data.put(SUPPLIER, suppliersToJson());
        data.put(SALE, salesToJson());
        data.put(SALE_DETAIL, saleDetailsToJson());
        data.put(PURCHASE, purchasesToJson());
        data.put(PURCHASE_DETAIL, purchaseDetailsToJson());
        data.put(STOCK_MOVEMENT, stockMovementsToJson());
        data.put(SETTINGS, settingsToJson());
        return data;
    }

    private JsonArray rolesToJson() {
        JsonArray array = new JsonArray();
        for (Role role : accessManager.getRoles()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", role.getId());
            json.addProperty("name", role.getName().name());
            JsonArray permissions = new JsonArray();
            for (String permission : role.getPermissions()) {
                permissions.add(permission);
            }
            json.add("permissions", permissions);
            array.add(json);
        }
        return array;
    }

    private JsonArray usersToJson() {
        JsonArray array = new JsonArray();
        for (User user : accessManager.getUsers()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", user.getId());
            json.addProperty("username", user.getUsername());
            json.addProperty("fullName", user.getFullName());
            json.addProperty("role", user.getRole().getName().name());
            json.addProperty("passwordHash", user.getPasswordHash());
            json.addProperty("salt", user.getSalt());
            json.addProperty("active", user.isActive());
            json.addProperty("passwordChangeRequired", user.isPasswordChangeRequired());
            json.addProperty("failedAttempts", user.getFailedAttempts());
            json.addProperty("lockedUntil", formatDateTime(user.getLockedUntil()));
            array.add(json);
        }
        return array;
    }

    private JsonArray customersToJson() {
        JsonArray array = new JsonArray();
        for (Customer customer : customerManager.getAllCustomers()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", customer.getId());
            json.addProperty("identificationType", customer.getIdentificationType().name());
            json.addProperty("identificationNumber", customer.getIdentificationNumber());
            json.addProperty("name", customer.getName());
            json.addProperty("phone", customer.getPhone());
            json.addProperty("email", customer.getEmail());
            json.addProperty("address", customer.getAddress());
            json.addProperty("active", customer.isActive());
            array.add(json);
        }
        return array;
    }

    private JsonArray productsToJson() {
        JsonArray array = new JsonArray();
        for (Product product : productCatalog.getAllProducts()) {
            array.add(toJson(product));
        }
        return array;
    }

    /**
     * The fields of a product, the same in product.json and in the collection "product".
     * ProductRepository also uses it.
     */
    public static JsonObject toJson(Product product) {
        JsonObject json = new JsonObject();
        json.addProperty("id", product.getId());
        json.addProperty("code", product.getCode());
        json.addProperty("name", product.getName());
        json.addProperty("description", product.getDescription());
        json.addProperty("category", product.getCategory().name());
        json.addProperty("brand", product.getBrand());
        json.addProperty("unitOfMeasure", product.getUnitOfMeasure().name());
        json.addProperty("location", product.getLocation());
        json.addProperty("purchaseCost", product.getPurchaseCost());
        json.addProperty("salePrice", product.getSalePrice());
        json.addProperty("minimumStock", product.getMinimumStock());
        json.addProperty("active", product.isActive());
        return json;
    }

    private JsonArray suppliersToJson() {
        JsonArray array = new JsonArray();
        for (Supplier supplier : purchasingManager.getAllSuppliers()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", supplier.getId());
            json.addProperty("ruc", supplier.getRuc());
            json.addProperty("name", supplier.getName());
            json.addProperty("contactPerson", supplier.getContactPerson());
            json.addProperty("phone", supplier.getPhone());
            json.addProperty("email", supplier.getEmail());
            json.addProperty("address", supplier.getAddress());
            json.addProperty("active", supplier.isActive());
            array.add(json);
        }
        return array;
    }

    private JsonArray salesToJson() {
        JsonArray array = new JsonArray();
        for (Sale sale : salesManager.getAllSales()) {
            array.add(toJson(sale));
        }
        return array;
    }

    /**
     * The lines of the sales go to saleDetail; every line has its own id and keeps the number
     * of its sale (saleNumber) to know which sale it belongs to.
     */
    private JsonArray saleDetailsToJson() {
        JsonArray array = new JsonArray();
        for (Sale sale : salesManager.getAllSales()) {
            for (SaleDetail detail : sale.getDetails()) {
                JsonObject json = new JsonObject();
                json.addProperty("id", detail.getId());
                json.addProperty("saleNumber", sale.getNumber());
                json.addProperty("productCode", detail.getProduct().getCode());
                json.addProperty("quantity", detail.getQuantity());
                json.addProperty("unitPrice", detail.getUnitPrice());
                json.addProperty("unitCost", detail.getUnitCost());
                json.addProperty("subtotal", detail.calculateSubtotal());
                array.add(json);
            }
        }
        return array;
    }

    private static JsonObject toJson(Sale sale) {
        JsonObject json = new JsonObject();
        json.addProperty("number", sale.getNumber());
        json.addProperty("dateTime", formatDateTime(sale.getDateTime()));
        json.addProperty("registeredBy", sale.getRegisteredBy().getUsername());
        json.addProperty("customer", sale.getCustomer().getIdentificationNumber());
        json.addProperty("paymentMethod", sale.getPaymentMethod().name());
        json.addProperty("vatRate", sale.getVatRate());
        json.addProperty("subtotal", sale.getSubtotal());
        json.addProperty("vatAmount", sale.getVatAmount());
        json.addProperty("total", sale.getTotal());
        json.addProperty("status", sale.getStatus().name());
        json.addProperty("voidReason", sale.getVoidReason());
        json.addProperty("voidDateTime", formatDateTime(sale.getVoidDateTime()));
        json.addProperty("voidedBy", sale.getVoidedBy() == null ? null : sale.getVoidedBy().getUsername());
        return json;
    }

    private JsonArray purchasesToJson() {
        JsonArray array = new JsonArray();
        for (Purchase purchase : purchasingManager.getPurchases(null, null)) {
            array.add(toJson(purchase));
        }
        return array;
    }

    /**
     * The lines of the purchases go to purchaseDetail, each one with its own id.
     */
    private JsonArray purchaseDetailsToJson() {
        JsonArray array = new JsonArray();
        for (Purchase purchase : purchasingManager.getPurchases(null, null)) {
            for (PurchaseDetail detail : purchase.getDetails()) {
                JsonObject json = new JsonObject();
                json.addProperty("id", detail.getId());
                json.addProperty("purchaseNumber", purchase.getNumber());
                json.addProperty("productCode", detail.getProduct().getCode());
                json.addProperty("quantity", detail.getQuantity());
                json.addProperty("unitCost", detail.getUnitCost());
                json.addProperty("subtotal", detail.calculateSubtotal());
                array.add(json);
            }
        }
        return array;
    }

    private static JsonObject toJson(Purchase purchase) {
        JsonObject json = new JsonObject();
        json.addProperty("number", purchase.getNumber());
        json.addProperty("dateTime", formatDateTime(purchase.getDateTime()));
        json.addProperty("registeredBy", purchase.getRegisteredBy().getUsername());
        json.addProperty("supplierRuc", purchase.getSupplier().getRuc());
        json.addProperty("supplierInvoiceNumber", purchase.getSupplierInvoiceNumber());
        json.addProperty("total", purchase.getTotal());
        return json;
    }

    private JsonArray stockMovementsToJson() {
        JsonArray array = new JsonArray();
        for (StockMovement movement : inventory.getAllMovements()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", movement.getId());
            json.addProperty("dateTime", formatDateTime(movement.getDateTime()));
            json.addProperty("productCode", movement.getProduct().getCode());
            json.addProperty("type", movement.getType().name());
            json.addProperty("quantity", movement.getQuantity());
            json.addProperty("saleNumber", movement.getSale() == null ? null : movement.getSale().getNumber());
            json.addProperty("purchaseNumber",
                    movement.getPurchase() == null ? null : movement.getPurchase().getNumber());
            json.addProperty("user", movement.getUser().getUsername());
            json.addProperty("reason", movement.getReason());
            array.add(json);
        }
        return array;
    }

    private JsonObject settingsToJson() {
        JsonObject json = new JsonObject();
        json.addProperty("vatRate", salesManager.getSettings().getVatRate());
        return json;
    }

    // =====================================================================
    // Load: every record of the array becomes an object of the model
    // =====================================================================

    /**
     * The roles are the three fixed roles of AccessManager (FR-01.1): role.json only says
     * which ones exist. A role name that is not one of them is an error.
     */
    private Map<String, Role> loadRoles() throws IOException {
        Map<String, Role> roles = new LinkedHashMap<>();
        for (Record record : readArray(ROLE)) {
            RoleName name = record.enumValue("name", RoleName.class);
            roles.put(name.name(), accessManager.findRole(name));
        }
        //if role.json does not exist yet, the three fixed roles of AccessManager are used
        if (roles.isEmpty()) {
            for (Role role : accessManager.getRoles()) {
                roles.put(role.getName().name(), role);
            }
        }
        return roles;
    }

    private Map<String, User> loadUsers(Map<String, Role> roles) throws IOException {
        Map<String, User> users = new LinkedHashMap<>();
        for (Record record : readArray(USER)) {
            Role role = record.find(roles, "role");
            User user = new User(record.integer("id"), record.text("username"), record.text("fullName"), role,
                    record.text("passwordHash"), record.text("salt"), record.bool("active"));
            //version 0.7.7 and older did not save these fields
            user.restoreSecurity(!record.isEmpty("passwordChangeRequired") && record.bool("passwordChangeRequired"),
                    record.isEmpty("failedAttempts") ? 0 : record.integer("failedAttempts"),
                    record.isEmpty("lockedUntil") ? null : record.dateTime("lockedUntil"));
            users.put(user.getUsername(), user);
        }
        return users;
    }

    private Map<String, Customer> loadCustomers() throws IOException {
        Map<String, Customer> customers = new LinkedHashMap<>();
        for (Record record : readArray(CUSTOMER)) {
            Customer customer = new Customer(record.integer("id"),
                    record.enumValue("identificationType", IdentificationType.class),
                    record.text("identificationNumber"), record.text("name"), record.optionalText("phone"),
                    record.optionalText("email"), record.optionalText("address"));
            if (!record.bool("active") && !customer.isFinalConsumer()) {
                customer.deactivate();
            }
            customers.put(customer.getIdentificationNumber(), customer);
        }
        return customers;
    }

    private Map<String, Product> loadProducts() throws IOException {
        Map<String, Product> products = new LinkedHashMap<>();
        for (Record record : readArray(PRODUCT)) {
            ProductInfo info = new ProductInfo(record.text("name"), record.enumValue("category", Category.class),
                    record.enumValue("unitOfMeasure", UnitOfMeasure.class))
                    .withDescription(record.optionalText("description")).withBrand(record.optionalText("brand"))
                    .withLocation(record.optionalText("location"))
                    .withPrices(record.decimal("purchaseCost"), record.decimal("salePrice"))
                    .withMinimumStock(record.number("minimumStock"));
            Product product = new Product(record.integer("id"), record.text("code"), info);
            if (!record.bool("active")) {
                product.deactivate();
            }
            products.put(product.getCode(), product);
        }
        return products;
    }

    private Map<String, Supplier> loadSuppliers() throws IOException {
        Map<String, Supplier> suppliers = new LinkedHashMap<>();
        for (Record record : readArray(SUPPLIER)) {
            Supplier supplier = new Supplier(record.integer("id"), record.text("ruc"), record.text("name"),
                    record.optionalText("contactPerson"), record.optionalText("phone"), record.optionalText("email"),
                    record.optionalText("address"));
            if (!record.bool("active")) {
                supplier.deactivate();
            }
            suppliers.put(supplier.getRuc(), supplier);
        }
        return suppliers;
    }

    private Map<Integer, Sale> loadSales(LoadedData data) throws IOException {
        Map<Integer, List<Record>> detailsBySale = groupLines(SALE_DETAIL, "saleNumber");
        Map<Integer, Sale> sales = new LinkedHashMap<>();
        for (Record record : readArray(SALE)) {
            int number = record.integer("number");
            Sale sale = new Sale(record.find(data.customers, "customer"), record.find(data.users, "registeredBy"),
                    record.decimal("vatRate"));
            sale.setPaymentMethod(record.enumValue("paymentMethod", PaymentMethod.class));
            for (Record line : detailsBySale.getOrDefault(number, new ArrayList<>())) {
                Product product = line.find(data.products, "productCode");
                //version 0.7.8 and older did not save the cost: the current one is saved from now on
                sale.restoreDetail(detailId(line), product, line.number("quantity"), line.decimal("unitPrice"),
                        line.isEmpty("unitCost") ? product.getPurchaseCost() : line.decimal("unitCost"));
            }
            //the totals are calculated again from the lines, not copied from the file
            sale.calculateTotal();
            sale.setNumber(number);
            sale.setDateTime(record.dateTime("dateTime"));
            if (record.enumValue("status", SaleStatus.class) == SaleStatus.VOIDED) {
                sale.restoreVoid(record.text("voidReason"), record.dateTime("voidDateTime"),
                        record.find(data.users, "voidedBy"));
            }
            sales.put(number, sale);
        }
        return sales;
    }

    private Map<Integer, Purchase> loadPurchases(LoadedData data) throws IOException {
        Map<Integer, List<Record>> detailsByPurchase = groupLines(PURCHASE_DETAIL, "purchaseNumber");
        Map<Integer, Purchase> purchases = new LinkedHashMap<>();
        for (Record record : readArray(PURCHASE)) {
            int number = record.integer("number");
            Purchase purchase = new Purchase(record.find(data.suppliers, "supplierRuc"),
                    record.find(data.users, "registeredBy"), record.optionalText("supplierInvoiceNumber"));
            for (Record line : detailsByPurchase.getOrDefault(number, new ArrayList<>())) {
                purchase.restoreDetail(detailId(line), line.find(data.products, "productCode"),
                        line.number("quantity"), line.decimal("unitCost"));
            }
            purchase.calculateTotal();
            purchase.setNumber(number);
            purchase.setDateTime(record.dateTime("dateTime"));
            purchases.put(number, purchase);
        }
        return purchases;
    }

    /**
     * Reads the lines of a detail file grouped by the number of their sale or purchase.
     */
    private Map<Integer, List<Record>> groupLines(String fileName, String numberField) throws IOException {
        Map<Integer, List<Record>> linesByNumber = new LinkedHashMap<>();
        for (Record line : readArray(fileName)) {
            int number = line.integer(numberField);
            linesByNumber.computeIfAbsent(number, k -> new ArrayList<>()).add(line);
        }
        return linesByNumber;
    }

    /**
     * The JSON files of version 0.7.7 and older have no id in the details: they get the number
     * of their record.
     */
    private static int detailId(Record line) throws IOException {
        return line.isEmpty("id") ? line.position : line.integer("id");
    }

    private List<StockMovement> loadStockMovements(LoadedData data) throws IOException {
        List<StockMovement> movements = new ArrayList<>();
        for (Record record : readArray(STOCK_MOVEMENT)) {
            Sale sale = record.isEmpty("saleNumber") ? null : record.findByNumber(data.sales, "saleNumber");
            Purchase purchase = record.isEmpty("purchaseNumber") ? null
                    : record.findByNumber(data.purchases, "purchaseNumber");
            movements.add(new StockMovement(record.integer("id"), record.dateTime("dateTime"),
                    record.find(data.products, "productCode"), record.enumValue("type", MovementType.class),
                    record.number("quantity"), sale, purchase, record.find(data.users, "user"),
                    record.optionalText("reason")));
        }
        return movements;
    }

    private Settings loadSettings() throws IOException {
        if (!source.exists(SETTINGS)) {
            return salesManager.getSettings();
        }
        JsonElement json = source.read(SETTINGS);
        if (!json.isJsonObject()) {
            throw new IOException(SETTINGS + ": se esperaba un objeto { ... }");
        }
        Record record = new Record(SETTINGS, 1, json.getAsJsonObject());
        return record.isEmpty("vatRate") ? salesManager.getSettings() : new Settings(record.decimal("vatRate"));
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    /**
     * Reads a file that has a JSON array. If the file does not exist, it returns no records.
     */
    private List<Record> readArray(String fileName) throws IOException {
        List<Record> records = new ArrayList<>();
        if (!source.exists(fileName)) {
            return records;
        }
        JsonElement json = source.read(fileName);
        if (!json.isJsonArray()) {
            throw new IOException(fileName + ": se esperaba una lista [ ... ]");
        }
        int position = 1;
        for (JsonElement element : json.getAsJsonArray()) {
            if (!element.isJsonObject()) {
                throw new IOException(fileName + ", registro " + position + ": se esperaba un objeto { ... }");
            }
            records.add(new Record(fileName, position, element.getAsJsonObject()));
            position++;
        }
        return records;
    }

    private static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.toString();
    }

    /**
     * One object of a JSON file. E22: every read says the file, the number of the record
     * and the field when something is missing or has a wrong value, for example
     * "product.json, registro 3: falta el campo \"salePrice\"".
     */
    private static class Record {

        private final String fileName;
        private final int position;
        private final JsonObject json;

        Record(String fileName, int position, JsonObject json) {
            this.fileName = fileName;
            this.position = position;
            this.json = json;
        }

        IOException error(String problem) {
            return new IOException(fileName + ", registro " + position + ": " + problem);
        }

        boolean isEmpty(String field) {
            return !json.has(field) || json.get(field).isJsonNull();
        }

        /**
         * A missing field or a null field means "no value" (for example, a customer without email).
         */
        String optionalText(String field) throws IOException {
            if (isEmpty(field)) {
                return null;
            }
            return required(field).getAsString();
        }

        String text(String field) throws IOException {
            String value = required(field).getAsString();
            if (value.isBlank()) {
                throw error("el campo \"" + field + "\" está vacío");
            }
            return value;
        }

        int integer(String field) throws IOException {
            try {
                return required(field).getAsInt();
            } catch (NumberFormatException e) {
                throw wrongValue(field);
            }
        }

        double number(String field) throws IOException {
            try {
                return required(field).getAsDouble();
            } catch (NumberFormatException e) {
                throw wrongValue(field);
            }
        }

        BigDecimal decimal(String field) throws IOException {
            try {
                return required(field).getAsBigDecimal();
            } catch (NumberFormatException e) {
                throw wrongValue(field);
            }
        }

        boolean bool(String field) throws IOException {
            JsonPrimitive value = required(field);
            if (!value.isBoolean()) {
                throw wrongValue(field);
            }
            return value.getAsBoolean();
        }

        LocalDateTime dateTime(String field) throws IOException {
            try {
                return LocalDateTime.parse(text(field));
            } catch (DateTimeParseException e) {
                throw wrongValue(field);
            }
        }

        <E extends Enum<E>> E enumValue(String field, Class<E> type) throws IOException {
            try {
                return Enum.valueOf(type, text(field));
            } catch (IllegalArgumentException e) {
                throw wrongValue(field);
            }
        }

        /**
         * Finds the object that the field points to (like a foreign key).
         */
        <V> V find(Map<String, V> map, String field) throws IOException {
            V value = map.get(text(field));
            if (value == null) {
                throw error("no existe " + text(field) + " (campo \"" + field + "\")");
            }
            return value;
        }

        /**
         * Finds the sale or purchase that the field points to by its number.
         */
        <V> V findByNumber(Map<Integer, V> map, String field) throws IOException {
            V value = map.get(integer(field));
            if (value == null) {
                throw error("no existe el número " + integer(field) + " (campo \"" + field + "\")");
            }
            return value;
        }

        private JsonPrimitive required(String field) throws IOException {
            if (isEmpty(field)) {
                throw error("falta el campo \"" + field + "\"");
            }
            JsonElement value = json.get(field);
            if (!value.isJsonPrimitive()) {
                throw wrongValue(field);
            }
            return value.getAsJsonPrimitive();
        }

        private IOException wrongValue(String field) {
            return error("el campo \"" + field + "\" no tiene un valor válido (" + json.get(field) + ")");
        }
    }
}
