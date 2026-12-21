package ec.edu.espe.provstock.persistence;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import ec.edu.espe.provstock.controller.IdGenerator;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.bson.Document;

/**
 * The numbers of the new records come from the collection "counters" of the database: one
 * document per sequence, for example {_id: "sale", value: 125}. MongoDB adds 1 with $inc in one
 * single step, so two computers that save at the same time get different numbers.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class MongoIdGenerator implements IdGenerator {

    public static final String COLLECTION = "counters";
    private static final String VALUE = "value";

    private final MongoCollection<Document> counters;

    public MongoIdGenerator(MongoDbStore store) {
        this.counters = store.getCollection(COLLECTION);
    }

    @Override
    public int reserve(String sequence, int highestUsed, int count) {
        try {
            //the first time, the counter starts after the numbers that already exist
            counters.updateOne(Filters.eq("_id", sequence), Updates.max(VALUE, highestUsed),
                    new UpdateOptions().upsert(true));
            Document counter = counters.findOneAndUpdate(Filters.eq("_id", sequence), Updates.inc(VALUE, count),
                    new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
            return ((Number) counter.get(VALUE)).intValue() - count + 1;
        } catch (MongoException e) {
            throw new UncheckedIOException(new IOException("no se pudo pedir el número a la base de datos ("
                    + e.getMessage() + ")", e));
        }
    }
}
