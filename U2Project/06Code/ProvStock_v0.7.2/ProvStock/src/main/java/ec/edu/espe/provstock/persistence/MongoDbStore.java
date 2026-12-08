package ec.edu.espe.provstock.persistence;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.bson.Document;

/**
 * The MongoDB Atlas database of ProvStock: one collection per class of the model, with the
 * same names as the JSON files (user, role, customer, product, supplier, sale, saleDetail,
 * purchase, purchaseDetail, stockMovement and settings). Each record is one document.
 *
 * To save, only the documents that changed are written: a new record is inserted and a
 * changed one is replaced, looking for it by its key ("id", or "number" for sales and
 * purchases). The details of sales and purchases are written again only if they changed.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class MongoDbStore implements DataStore, AutoCloseable {

    private static final String SETTINGS = "settings";
    private static final int TIMEOUT_SECONDS = 10;

    //the field that identifies each document of the collection (like a primary key)
    private static final Map<String, String> KEYS = Map.of(
            "role", "id", "user", "id", "customer", "id", "product", "id", "supplier", "id",
            "stockMovement", "id", "sale", "number", "purchase", "number");

    private final MongoClient client;
    private final MongoDatabase database;
    private final String databaseName;

    //what is saved in the database now, so only the changes are written
    private final Map<String, Map<Long, JsonObject>> savedDocuments = new HashMap<>();
    private final Map<String, JsonElement> savedCollections = new HashMap<>();

    /**
     * Connects to the cluster and checks the connection with the command "ping".
     *
     * @throws IOException if the cluster can not be reached (no internet, wrong password, IP not allowed)
     */
    public MongoDbStore(DatabaseConfig config) throws IOException {
        this.databaseName = config.getDatabaseName();
        try {
            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(new ConnectionString(config.getUri()))
                    .applyToClusterSettings(builder -> builder.serverSelectionTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    .build();
            this.client = MongoClients.create(settings);
        } catch (IllegalArgumentException e) {
            throw new IOException("la cadena de conexión (mongodb.uri) no es válida: " + e.getMessage(), e);
        }
        try {
            this.database = client.getDatabase(databaseName);
            database.runCommand(new Document("ping", 1));
        } catch (MongoException e) {
            client.close();
            throw new IOException("no se pudo conectar a MongoDB Atlas. Revise el internet, la contraseña de "
                    + DatabaseConfig.FILE + " y que su IP esté permitida en Atlas (Network Access). Detalle: "
                    + e.getMessage(), e);
        }
    }

    @Override
    public String getName() {
        return "MongoDB Atlas (base " + databaseName + ")";
    }

    /**
     * Used by ProductRepository to work directly with the collection "product".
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
                savedCollections.put(collection, json.deepCopy());
                return json;
            }
            String key = KEYS.get(collection);
            FindIterable<Document> documents = key == null ? getCollection(name).find()
                    : getCollection(name).find().sort(Sorts.ascending(key));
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
            } else if (KEYS.containsKey(collection)) {
                writeChangedDocuments(collection, data.getAsJsonArray());
            } else {
                writeWholeCollection(collection, data.getAsJsonArray());
            }
        } catch (MongoException e) {
            throw error(name, e);
        }
    }

    /**
     * Insert (upsert) the new documents, replace the changed ones and delete the ones that are
     * no longer in the program.
     */
    private void writeChangedDocuments(String collection, JsonArray array) {
        String key = KEYS.get(collection);
        MongoCollection<Document> documents = database.getCollection(collection);
        Map<Long, JsonObject> saved = savedDocuments.computeIfAbsent(collection, c -> new HashMap<>());
        Set<Long> present = new HashSet<>();
        for (JsonElement element : array) {
            JsonObject json = element.getAsJsonObject();
            long id = json.get(key).getAsLong();
            present.add(id);
            if (!json.equals(saved.get(id))) {
                documents.replaceOne(Filters.eq(key, id), toDocument(json), new ReplaceOptions().upsert(true));
                saved.put(id, json.deepCopy());
            }
        }
        for (Long id : new ArrayList<>(saved.keySet())) {
            if (!present.contains(id)) {
                documents.deleteOne(Filters.eq(key, id));
                saved.remove(id);
            }
        }
    }

    /**
     * saleDetail and purchaseDetail have no key of their own: if something changed, the
     * collection is written again.
     */
    private void writeWholeCollection(String collection, JsonArray array) {
        if (array.equals(savedCollections.get(collection))) {
            return;
        }
        MongoCollection<Document> documents = database.getCollection(collection);
        documents.deleteMany(Filters.empty());
        List<Document> list = new ArrayList<>();
        for (JsonElement element : array) {
            list.add(toDocument(element.getAsJsonObject()));
        }
        if (!list.isEmpty()) {
            documents.insertMany(list);
        }
        savedCollections.put(collection, array.deepCopy());
    }

    private void writeSettings(JsonObject json) {
        if (json.equals(savedCollections.get(SETTINGS))) {
            return;
        }
        database.getCollection(SETTINGS).replaceOne(Filters.empty(), toDocument(json),
                new ReplaceOptions().upsert(true));
        savedCollections.put(SETTINGS, json.deepCopy());
    }

    /**
     * ProductRepository writes products directly; this keeps the record of what is saved,
     * so the next saveAll() does not write the same document again.
     */
    public void markSaved(String name, JsonObject json) {
        String collection = collectionName(name);
        String key = KEYS.get(collection);
        savedDocuments.computeIfAbsent(collection, c -> new HashMap<>())
                .put(json.get(key).getAsLong(), json.deepCopy());
    }

    private void remember(String collection, JsonArray array) {
        String key = KEYS.get(collection);
        if (key == null) {
            savedCollections.put(collection, array.deepCopy());
            return;
        }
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

    private static IOException error(String name, MongoException e) {
        return new IOException("MongoDB, colección " + collectionName(name) + ": " + e.getMessage(), e);
    }

    @Override
    public void close() {
        client.close();
    }
}
