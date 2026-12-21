package ec.edu.espe.provstock.persistence;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mongodb.ConnectionString;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.ClientSession;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.bson.Document;
import org.bson.conversions.Bson;

/**
 * The MongoDB Atlas database of ProvStock. Each class of the model that is saved has its
 * collection, with the same name as its JSON file: user, role, customer, product, supplier, sale,
 * saleDetail, purchase, purchaseDetail, stockMovement and settings (class Settings, one single
 * document). There are two more collections: loginHistory (class LoginAttempt, see
 * LoginHistoryRepository) and counters (the next numbers, see MongoIdGenerator).
 *
 * To save, only the documents that changed are written: a new record is inserted and a changed
 * one is replaced, looking for it by its key ("id", or "number" for sales and purchases). All
 * the documents of one operation are written in one transaction: they are saved together or
 * none of them is saved. The unique indexes stop repeated ids, numbers, codes, identifications,
 * RUC and usernames.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class MongoDbStore implements DataStore, AutoCloseable {

    private static final String SETTINGS = "settings";
    private static final String SALE_DETAIL = "saleDetail";
    private static final String PURCHASE_DETAIL = "purchaseDetail";
    private static final String STOCK_MOVEMENT = "stockMovement";
    private static final int TIMEOUT_SECONDS = 10;
    private static final int WRITE_CONFLICT = 112;

    //the field that identifies each document of the collection (like a primary key)
    private static final Map<String, String> KEYS = Map.of(
            "role", "id", "user", "id", "customer", "id", "product", "id", "supplier", "id",
            STOCK_MOVEMENT, "id", "sale", "number", "purchase", "number", SALE_DETAIL, "id", PURCHASE_DETAIL, "id");

    private final MongoClient client;
    private final MongoDatabase database;
    private final String databaseName;
    //Atlas is a replica set, so it has transactions; a single local server does not
    private final boolean hasTransactions;
    //the transaction that is open now, or null
    private ClientSession session;

    //what is saved in the database now, so only the changes are written
    private final Map<String, Map<Long, JsonObject>> savedDocuments = new HashMap<>();
    private JsonObject savedSettings;
    //copies of the last two, to go back if the transaction is cancelled
    private Map<String, Map<Long, JsonObject>> documentsBefore = new HashMap<>();
    private JsonObject settingsBefore;
    //problems that do not stop the program (for example, repeated data that does not allow an index)
    private final List<String> warnings = new ArrayList<>();

    /**
     * Connects to the cluster and checks the connection with the command "hello".
     *
     * @throws IOException if the cluster can not be reached (no internet, wrong password, IP not allowed)
     */
    public MongoDbStore(DatabaseConfig config) throws IOException {
        this(createClient(config), config.getDatabaseName());
    }

    /**
     * Uses a client that already exists (the tests use it).
     */
    MongoDbStore(MongoClient client, String databaseName) throws IOException {
        this.client = client;
        this.databaseName = databaseName;
        try {
            this.database = client.getDatabase(databaseName);
            Document hello = database.runCommand(new Document("hello", 1));
            this.hasTransactions = hello.containsKey("setName");
            addMissingDetailIds(SALE_DETAIL, "saleNumber");
            addMissingDetailIds(PURCHASE_DETAIL, "purchaseNumber");
            createIndexes();
        } catch (MongoException e) {
            client.close();
            throw new IOException("no se pudo conectar a MongoDB Atlas. Revise el internet, los datos de "
                    + DatabaseConfig.FILE + " y que su IP esté permitida en Atlas (Network Access). Detalle: "
                    + e.getMessage(), e);
        }
    }

    private static MongoClient createClient(DatabaseConfig config) throws IOException {
        try {
            return MongoClients.create(MongoClientSettings.builder()
                    .applyConnectionString(new ConnectionString(config.getUri()))
                    .applyToClusterSettings(builder -> builder.serverSelectionTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    .build());
        } catch (IllegalArgumentException e) {
            throw new IOException("la cadena de conexión (mongodb.uri) no es válida: " + e.getMessage(), e);
        }
    }

    // =====================================================================
    // Preparation of the database
    // =====================================================================
    /**
     * The details saved by version 0.7.7 and older have no id: they get one, in the order of
     * their sale or purchase.
     */
    private void addMissingDetailIds(String name, String numberField) {
        MongoCollection<Document> details = database.getCollection(name);
        Bson withoutId = Filters.exists("id", false);
        if (details.find(withoutId).first() == null) {
            return;
        }
        Document last = details.find(Filters.exists("id")).sort(Sorts.descending("id")).first();
        int highest = last == null ? 0 : ((Number) last.get("id")).intValue();
        MongoIdGenerator generator = new MongoIdGenerator(this);
        List<Document> pending = new ArrayList<>();
        for (Document detail : details.find(withoutId).sort(Sorts.ascending(numberField, "_id"))) {
            pending.add(detail);
        }
        int id = generator.reserve(name, highest, pending.size());
        for (Document detail : pending) {
            details.updateOne(Filters.and(Filters.eq("_id", detail.get("_id")), withoutId), Updates.set("id", id));
            id++;
        }
    }

    /**
     * Unique indexes for the keys, so the database itself rejects repeated records, and normal
     * indexes for the fields used in the searches.
     */
    private void createIndexes() {
        for (Map.Entry<String, String> key : KEYS.entrySet()) {
            createIndex(key.getKey(), Indexes.ascending(key.getValue()), uniqueIfExists(key.getValue()));
        }
        createIndex("user", Indexes.ascending("username"), new IndexOptions().unique(true));
        createIndex("customer", Indexes.ascending("identificationNumber"), new IndexOptions().unique(true));
        createIndex("product", Indexes.ascending("code"), new IndexOptions().unique(true));
        createIndex("supplier", Indexes.ascending("ruc"), new IndexOptions().unique(true));
        //the invoice is optional: only the ones with a text can not be repeated for the same supplier
        createIndex("purchase", Indexes.ascending("supplierRuc", "supplierInvoiceNumber"),
                new IndexOptions().unique(true).partialFilterExpression(Filters.gt("supplierInvoiceNumber", "")));
        createIndex(SALE_DETAIL, Indexes.ascending("saleNumber"), new IndexOptions());
        createIndex(PURCHASE_DETAIL, Indexes.ascending("purchaseNumber"), new IndexOptions());
        createIndex(STOCK_MOVEMENT, Indexes.ascending("productCode"), new IndexOptions());
        createIndex(LoginHistoryRepository.COLLECTION, Indexes.descending("dateTime"), new IndexOptions());
    }

    /**
     * A document without the field is not counted as repeated.
     */
    private static IndexOptions uniqueIfExists(String field) {
        return new IndexOptions().unique(true).partialFilterExpression(Filters.exists(field));
    }

    private void createIndex(String name, Bson fields, IndexOptions options) {
        try {
            database.getCollection(name).createIndex(fields, options);
        } catch (MongoException e) {
            //the program works without the index; the message says which data must be corrected
            warnings.add("No se creó un índice de la colección " + name + ": " + e.getMessage());
        }
    }

    /**
     * @return the problems found when the database was prepared (empty if there are none)
     */
    public List<String> getWarnings() {
        return warnings;
    }

    @Override
    public String getName() {
        return "MongoDB Atlas (base " + databaseName + ")";
    }

    // =====================================================================
    // Transaction
    // =====================================================================
    @Override
    public void begin() throws IOException {
        documentsBefore = new HashMap<>();
        savedDocuments.forEach((name, documents) -> documentsBefore.put(name, new HashMap<>(documents)));
        settingsBefore = savedSettings;
        if (!hasTransactions) {
            return;
        }
        try {
            session = client.startSession();
            session.startTransaction();
        } catch (MongoException e) {
            closeSession();
            throw new IOException("sin conexión con MongoDB (" + e.getMessage() + ")", e);
        }
    }

    @Override
    public void commit() throws IOException {
        if (session == null) {
            return;
        }
        try {
            session.commitTransaction();
        } catch (MongoException e) {
            throw error("transacción", e);
        }
        closeSession();
    }

    @Override
    public void rollback() {
        if (session != null) {
            try {
                if (session.hasActiveTransaction()) {
                    session.abortTransaction();
                }
            } catch (MongoException e) {
                //without connection the server cancels the transaction by itself
                System.err.println("MongoDB: " + e.getMessage());
            }
            closeSession();
        }
        savedDocuments.clear();
        savedDocuments.putAll(documentsBefore);
        savedSettings = settingsBefore;
    }

    private void closeSession() {
        if (session != null) {
            session.close();
            session = null;
        }
    }

    // =====================================================================
    // Read and write
    // =====================================================================
    /**
     * Used by the repositories to work directly with a collection.
     */
    public MongoCollection<Document> getCollection(String name) {
        return database.getCollection(collectionName(name));
    }

    @Override
    public boolean exists(String name) throws IOException {
        try {
            return getCollection(name).find().first() != null;
        } catch (MongoException e) {
            throw error(name, e);
        }
    }

    @Override
    public JsonElement read(String name) throws IOException {
        String collection = collectionName(name);
        try {
            if (SETTINGS.equals(collection)) {
                Document document = getCollection(name).find().first();
                JsonObject json = document == null ? new JsonObject() : toJson(document);
                savedSettings = json.deepCopy();
                return json;
            }
            FindIterable<Document> documents = getCollection(name).find().sort(Sorts.ascending(KEYS.get(collection)));
            JsonArray array = new JsonArray();
            for (Document document : documents) {
                array.add(toJson(document));
            }
            remember(collection, array);
            return array;
        } catch (MongoException e) {
            throw error(name, e);
        }
    }

    @Override
    public void write(String name, JsonElement data) throws IOException {
        String collection = collectionName(name);
        try {
            if (SETTINGS.equals(collection)) {
                writeSettings(data.getAsJsonObject());
            } else {
                writeChangedDocuments(collection, data.getAsJsonArray());
            }
        } catch (MongoException e) {
            throw error(name, e);
        }
    }

    /**
     * Inserts the new documents and replaces the changed ones, one by one. A new document is
     * never written over an existing one: if another computer already used the key, the unique
     * index rejects it. Nothing is deleted, because the program only deactivates or voids.
     */
    private void writeChangedDocuments(String collection, JsonArray array) throws IOException {
        String key = KEYS.get(collection);
        Map<Long, JsonObject> saved = savedDocuments.computeIfAbsent(collection, c -> new HashMap<>());
        Set<String> productsOut = new HashSet<>();
        for (JsonElement element : array) {
            JsonObject json = element.getAsJsonObject();
            long id = json.get(key).getAsLong();
            if (json.equals(saved.get(id))) {
                continue;
            }
            if (saved.containsKey(id)) {
                replaceDocument(collection, Filters.eq(key, id), toDocument(json));
            } else {
                insertDocument(collection, toDocument(json));
                if (STOCK_MOVEMENT.equals(collection) && json.get("quantity").getAsDouble() < 0) {
                    productsOut.add(json.get("productCode").getAsString());
                }
            }
            saved.put(id, json.deepCopy());
        }
        if (!productsOut.isEmpty()) {
            checkStock(productsOut);
        }
    }

    private void insertDocument(String collection, Document document) {
        MongoCollection<Document> documents = database.getCollection(collection);
        if (session == null) {
            documents.insertOne(document);
        } else {
            documents.insertOne(session, document);
        }
    }

    private void replaceDocument(String collection, Bson filter, Document document) throws IOException {
        MongoCollection<Document> documents = database.getCollection(collection);
        long found = session == null ? documents.replaceOne(filter, document, new ReplaceOptions()).getMatchedCount()
                : documents.replaceOne(session, filter, document, new ReplaceOptions()).getMatchedCount();
        if (found == 0) {
            throw new StaleDataException("un registro de la colección " + collection + " ya no existe en la base");
        }
    }

    /**
     * The stock of each computer was read when the program started; another computer could have
     * sold the same product. The sum of the movements in the database can not be negative.
     */
    private void checkStock(Set<String> productCodes) throws IOException {
        List<Bson> sumByProduct = List.of(Aggregates.match(Filters.in("productCode", productCodes)),
                Aggregates.group("$productCode", Accumulators.sum("stock", "$quantity")));
        MongoCollection<Document> movements = database.getCollection(STOCK_MOVEMENT);
        for (Document sum : session == null ? movements.aggregate(sumByProduct)
                : movements.aggregate(session, sumByProduct)) {
            if (((Number) sum.get("stock")).doubleValue() < -0.0005) {
                throw new StaleDataException("ya no hay stock suficiente de " + sum.get("_id")
                        + ": otra computadora registró una salida de ese producto");
            }
        }
    }

    private void writeSettings(JsonObject json) {
        if (json.equals(savedSettings)) {
            return;
        }
        MongoCollection<Document> settings = database.getCollection(SETTINGS);
        ReplaceOptions createIfMissing = new ReplaceOptions().upsert(true);
        if (session == null) {
            settings.replaceOne(Filters.empty(), toDocument(json), createIfMissing);
        } else {
            settings.replaceOne(session, Filters.empty(), toDocument(json), createIfMissing);
        }
        savedSettings = json.deepCopy();
    }

    /**
     * Create of one record, inside the open transaction. ProductRepository uses it.
     *
     * @throws UncheckedIOException if it could not be saved
     */
    void insert(String collection, JsonObject json) {
        try {
            insertDocument(collection, toDocument(json));
            markSaved(collection, json);
        } catch (MongoException e) {
            throw new UncheckedIOException(error(collection, e));
        }
    }

    /**
     * Update of some fields of one record, inside the open transaction. ProductRepository uses it.
     *
     * @param json the record with its new values, to remember what is saved
     * @throws UncheckedIOException if it could not be saved
     */
    void update(String collection, Bson filter, Bson change, JsonObject json) {
        try {
            MongoCollection<Document> documents = database.getCollection(collection);
            long found = session == null ? documents.updateOne(filter, change).getMatchedCount()
                    : documents.updateOne(session, filter, change).getMatchedCount();
            if (found == 0) {
                throw new UncheckedIOException(new StaleDataException("un registro de la colección " + collection
                        + " ya no existe en la base"));
            }
            markSaved(collection, json);
        } catch (MongoException e) {
            throw new UncheckedIOException(error(collection, e));
        }
    }

    /**
     * Keeps the record of what is saved, so the next save does not write the same document again.
     */
    private void markSaved(String collection, JsonObject json) {
        savedDocuments.computeIfAbsent(collection, c -> new HashMap<>())
                .put(json.get(KEYS.get(collection)).getAsLong(), json.deepCopy());
    }

    private void remember(String collection, JsonArray array) {
        String key = KEYS.get(collection);
        Map<Long, JsonObject> saved = new HashMap<>();
        for (JsonElement element : array) {
            JsonObject json = element.getAsJsonObject();
            if (json.has(key) && json.get(key).isJsonPrimitive()) {
                saved.put(json.get(key).getAsLong(), json.deepCopy());
            }
        }
        savedDocuments.put(collection, saved);
    }

    // =====================================================================
    // Conversion between the JSON of Gson and the documents of MongoDB
    // =====================================================================
    static Document toDocument(JsonObject json) {
        return Document.parse(json.toString());
    }

    /**
     * The document without the "_id" that MongoDB adds. Numbers written by MongoDB in the
     * extended form ({"$numberDecimal": "8.33"}) are changed to plain numbers.
     */
    static JsonObject toJson(Document document) {
        Document copy = new Document(document);
        copy.remove("_id");
        JsonObject json = JsonParser.parseString(copy.toJson()).getAsJsonObject();
        for (String field : new ArrayList<>(json.keySet())) {
            JsonElement value = json.get(field);
            if (value.isJsonObject() && value.getAsJsonObject().size() == 1) {
                String type = value.getAsJsonObject().keySet().iterator().next();
                if (type.startsWith("$number")) {
                    String number = value.getAsJsonObject().get(type).getAsString();
                    json.add(field, new JsonPrimitive(new BigDecimal(number)));
                }
            }
        }
        return json;
    }

    private static String collectionName(String name) {
        return name.endsWith(".json") ? name.substring(0, name.length() - ".json".length()) : name;
    }

    /**
     * A repeated key or a write conflict means that another computer saved first.
     */
    private static IOException error(String name, MongoException e) {
        if (ErrorCategory.fromErrorCode(e.getCode()) == ErrorCategory.DUPLICATE_KEY) {
            return new StaleDataException("otra computadora ya registró el mismo dato en " + collectionName(name), e);
        }
        if (e.getCode() == WRITE_CONFLICT) {
            return new StaleDataException("otra computadora está guardando el mismo dato; intente otra vez", e);
        }
        return new IOException("MongoDB, colección " + collectionName(name) + ": " + e.getMessage(), e);
    }

    @Override
    public void close() {
        client.close();
    }
}
