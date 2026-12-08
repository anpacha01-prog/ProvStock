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
import ec.edu.espe.provstock.model.MovementType;
import ec.edu.espe.provstock.model.PaymentMethod;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseDetail;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleDetail;
import ec.edu.espe.provstock.model.SaleStatus;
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

/**
 * Persistence: saves and reads ALL the data of ProvStock, ONE SET OF DATA PER CLASS of the model
 * (user, role, customer, product, supplier, sale, saleDetail, purchase, purchaseDetail,
 * stockMovement) plus settings for the VAT rate.
 *
 * Since version 0.7.2 the data is in the MongoDB Atlas database (MongoDbStore, one collection
 * per class) and the JSON files of the "data" folder (JsonFileStore) are its backup: every save
 * writes the JSON files first and then the database. If there is no connection, the program
 * can work only with the JSON files.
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

    private final JsonFileStore jsonFiles = new JsonFileStore();
    //where the data is read and written: the database, or the JSON files if there is no connection
    private DataStore store = jsonFiles;
    //the JSON files, when the data is in the database
    private DataStore backup;

    //associations: the control classes whose data is saved
    private final AccessManager accessManager;
    private final CustomerManager customerManager;
    private final ProductCatalog productCatalog;
    private final Inventory inventory;
    private final SalesManager salesManager;
    private final PurchasingManager purchasingManager;

    public FileManager(AccessManager accessManager, CustomerManager customerManager, ProductCatalog productCatalog,
            Inventory inventory, SalesManager salesManager, PurchasingManager purchasingManager) {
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
        this.backup = jsonFiles;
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
     * Writes ALL the data again. It is called after every operation that changes data
     * (CC-14), so the files always have the current data: what was there, what is new and what changed.
     */
    public void saveAll() {
        try {
            saveRoles();
            saveUsers();
            saveCustomers();
            saveProducts();
            saveSuppliers();
            saveSales();
            savePurchases();
            saveStockMovements();
            saveSettings();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudieron guardar los datos: " + e.getMessage(), e);
        }
    }

    /**
     * Reads all the JSON files. The order matters: first the objects that others point to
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
        salesManager.restoreData(new ArrayList<>(data.sales.values()), loadVatRate());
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
    private void saveRoles() throws IOException {
        JsonArray array = new JsonArray();
        for (Role role : accessManager.getRoles()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", role.getId());
            json.addProperty("name", role.getName());
            JsonArray permissions = new JsonArray();
            for (String permission : role.getPermissions()) {
                permissions.add(permission);
            }
            json.add("permissions", permissions);
            array.add(json);
        }
        write(ROLE, array);
    }

    private void saveUsers() throws IOException {
        JsonArray array = new JsonArray();
        for (User user : accessManager.getUsers()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", user.getId());
            json.addProperty("username", user.getUsername());
            json.addProperty("fullName", user.getFullName());
            json.addProperty("role", user.getRole().getName());
            json.addProperty("passwordHash", user.getPasswordHash());
            json.addProperty("salt", user.getSalt());
            json.addProperty("active", user.isActive());
            array.add(json);
        }
        write(USER, array);
    }

    private void saveCustomers() throws IOException {
        JsonArray array = new JsonArray();
        for (Customer customer : customerManager.getAllCustomers()) {
            JsonObject json = new JsonObject();
            json.addProperty("id", customer.getId());
            json.addProperty("identificationType", customer.getIdentificationType());
            json.addProperty("identificationNumber", customer.getIdentificationNumber());
            json.addProperty("name", customer.getName());
            json.addProperty("phone", customer.getPhone());
            json.addProperty("email", customer.getEmail());
            json.addProperty("address", customer.getAddress());
            json.addProperty("active", customer.isActive());
            array.add(json);
        }
        write(CUSTOMER, array);
    }

    private void saveProducts() throws IOException {
        JsonArray array = new JsonArray();
        for (Product product : productCatalog.getAllProducts()) {
            array.add(toJson(product));
        }
        write(PRODUCT, array);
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

    private void saveSuppliers() throws IOException {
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
        write(SUPPLIER, array);
    }

    /**
     * The sales go to sale.json and their lines to saleDetail.json; every line keeps
     * the number of its sale (saleNumber) to know which sale it belongs to.
     */
    private void saveSales() throws IOException {
        JsonArray sales = new JsonArray();
        JsonArray details = new JsonArray();
        for (Sale sale : salesManager.getAllSales()) {
            sales.add(toJson(sale));
            for (SaleDetail detail : sale.getDetails()) {
                JsonObject line = new JsonObject();
                line.addProperty("saleNumber", sale.getNumber());
                line.addProperty("productCode", detail.getProduct().getCode());
                line.addProperty("quantity", detail.getQuantity());
                line.addProperty("unitPrice", detail.getUnitPrice());
                line.addProperty("subtotal", detail.calculateSubtotal());
                details.add(line);
            }
        }
        write(SALE, sales);
        write(SALE_DETAIL, details);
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

    /**
     * The purchases go to purchase.json and their lines to purchaseDetail.json.
     */
    private void savePurchases() throws IOException {
        JsonArray purchases = new JsonArray();
        JsonArray details = new JsonArray();
        for (Purchase purchase : purchasingManager.getPurchases(null, null)) {
            purchases.add(toJson(purchase));
            for (PurchaseDetail detail : purchase.getDetails()) {
                JsonObject line = new JsonObject();
                line.addProperty("purchaseNumber", purchase.getNumber());
                line.addProperty("productCode", detail.getProduct().getCode());
                line.addProperty("quantity", detail.getQuantity());
                line.addProperty("unitCost", detail.getUnitCost());
                line.addProperty("subtotal", detail.calculateSubtotal());
                details.add(line);
            }
        }
        write(PURCHASE, purchases);
        write(PURCHASE_DETAIL, details);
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

    private void saveStockMovements() throws IOException {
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
        write(STOCK_MOVEMENT, array);
    }

    private void saveSettings() throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("vatRate", salesManager.getVatRate());
        write(SETTINGS, json);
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
            String name = record.text("name");
            try {
                roles.put(name, accessManager.findRole(name));
            } catch (NoSuchElementException e) {
                throw record.error("el rol \"" + name + "\" no existe");
            }
        }
        //if role.json does not exist yet, the three fixed roles of AccessManager are used
        if (roles.isEmpty()) {
            for (Role role : accessManager.getRoles()) {
                roles.put(role.getName(), role);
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
            users.put(user.getUsername(), user);
        }
        return users;
    }

    private Map<String, Customer> loadCustomers() throws IOException {
        Map<String, Customer> customers = new LinkedHashMap<>();
        for (Record record : readArray(CUSTOMER)) {
            Customer customer = new Customer(record.integer("id"), record.text("identificationType"),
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
                sale.restoreDetail(line.find(data.products, "productCode"), line.number("quantity"),
                        line.decimal("unitPrice"));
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
                purchase.restoreDetail(line.find(data.products, "productCode"), line.number("quantity"),
                        line.decimal("unitCost"));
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

    private BigDecimal loadVatRate() throws IOException {
        if (!store.exists(SETTINGS)) {
            return salesManager.getVatRate();
        }
        JsonElement json = read(SETTINGS);
        if (!json.isJsonObject()) {
            throw new IOException(SETTINGS + ": se esperaba un objeto { ... }");
        }
        Record record = new Record(SETTINGS, 1, json.getAsJsonObject());
        return record.isEmpty("vatRate") ? salesManager.getVatRate() : record.decimal("vatRate");
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    /**
     * Writes the JSON files first (backup) and then the database, so the backup always has
     * the last data even if the connection fails.
     */
    private void write(String fileName, JsonElement json) throws IOException {
        if (backup != null) {
            backup.write(fileName, json);
        }
        store.write(fileName, json);
    }

    private JsonElement read(String fileName) throws IOException {
        return store.read(fileName);
    }

    /**
     * Reads a file that has a JSON array. If the file does not exist, it returns no records.
     */
    private List<Record> readArray(String fileName) throws IOException {
        List<Record> records = new ArrayList<>();
        if (!store.exists(fileName)) {
            return records;
        }
        JsonElement json = read(fileName);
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
