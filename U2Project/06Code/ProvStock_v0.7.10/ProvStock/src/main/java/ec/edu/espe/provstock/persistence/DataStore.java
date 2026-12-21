package ec.edu.espe.provstock.persistence;

import com.google.gson.JsonElement;
import java.io.IOException;

/**
 * Place where FileManager reads and writes the data of each class of the model.
 * There are two: JsonFileStore (the JSON files of the "data" folder, used as a backup) and
 * MongoDbStore (the collections of the MongoDB Atlas database).
 *
 * The name of each set of data is the name of its JSON file (user.json, product.json...);
 * in MongoDB it is the collection with the same name without ".json".
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public interface DataStore {

    /**
     * @return a short text for the messages, for example "MongoDB Atlas (provstock)"
     */
    String getName();

    /**
     * @return true if there is saved data with this name (the file exists or the collection has documents)
     */
    boolean exists(String name) throws IOException;

    /**
     * @return a JSON array with one object per record (settings.json is a single object)
     */
    JsonElement read(String name) throws IOException;

    void write(String name, JsonElement data) throws IOException;

    /**
     * Starts a group of writes that is saved complete or not at all (a transaction). The JSON
     * files do not need it: each file is replaced only when it was written complete.
     */
    default void begin() throws IOException {
    }

    /**
     * Confirms all the writes since begin().
     */
    default void commit() throws IOException {
    }

    /**
     * Cancels all the writes since begin().
     */
    default void rollback() {
    }
}
