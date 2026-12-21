package ec.edu.espe.provstock.persistence;

import com.google.gson.JsonObject;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.Document;
import org.bson.conversions.Bson;

/**
 * CRUD of Product directly on the MongoDB collection "product":
 * Create = insertOne, Read all / Find = find, Update = updateOne ($set),
 * Delete = updateOne that sets active = false (logical delete, so the old sales keep the product).
 *
 * The documents have the same fields as product.json. The stock is not saved here: it is
 * calculated from the collection "stockMovement". The writes are part of the transaction that
 * FileManager.runAndSave() opens, so the product and its initial stock are saved together.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProductRepository {

    private static final String COLLECTION = "product";

    private final MongoDbStore store;
    private final MongoCollection<Document> products;

    public ProductRepository(MongoDbStore store) {
        this.store = store;
        this.products = store.getCollection(COLLECTION);
    }

    /**
     * Create: inserts the new product as a document.
     */
    public void insert(Product product) {
        store.insert(COLLECTION, FileManager.toJson(product));
    }

    /**
     * Read all / Find: searches by code, name, description or brand (without caring about
     * capital letters) and by category.
     *
     * @return the codes of the products found, ordered by id
     */
    public List<String> findCodes(String text, Category category, boolean includeInactive) {
        List<Bson> filters = new ArrayList<>();
        if (text != null && !text.isBlank()) {
            String pattern = Pattern.quote(text.trim());
            filters.add(Filters.or(Filters.regex("code", pattern, "i"), Filters.regex("name", pattern, "i"),
                    Filters.regex("description", pattern, "i"), Filters.regex("brand", pattern, "i")));
        }
        if (category != null) {
            filters.add(Filters.eq("category", category.name()));
        }
        if (!includeInactive) {
            filters.add(Filters.eq("active", true));
        }
        Bson filter = filters.isEmpty() ? Filters.empty() : Filters.and(filters);
        List<String> codes = new ArrayList<>();
        for (Document document : products.find(filter).sort(Sorts.ascending("id"))) {
            codes.add(document.getString("code"));
        }
        return codes;
    }

    /**
     * Update: changes the fields of the product with this code. The code and the id do not change.
     */
    public void update(Product product) {
        JsonObject json = FileManager.toJson(product);
        Document fields = MongoDbStore.toDocument(json);
        fields.remove("id");
        fields.remove("code");
        store.update(COLLECTION, Filters.eq("code", product.getCode()), new Document("$set", fields), json);
    }

    /**
     * Delete (logical): the document stays in the collection with active = false.
     */
    public void deactivate(Product product) {
        store.update(COLLECTION, Filters.eq("code", product.getCode()), Updates.set("active", false),
                FileManager.toJson(product));
    }

    /**
     * Reactivate: the document has active = true again.
     */
    public void reactivate(Product product) {
        store.update(COLLECTION, Filters.eq("code", product.getCode()), Updates.set("active", true),
                FileManager.toJson(product));
    }
}
