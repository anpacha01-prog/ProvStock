package ec.edu.espe.provstock.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * The JSON files of the "data" folder, one file per class of the model. Since version 0.7.2
 * they are the backup of the MongoDB database, and they are used when there is no connection.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class JsonFileStore implements DataStore {

    public static final String DATA_FOLDER = "data";

    //pretty printing makes the files easy to read; nulls are written so every record has all its fields
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls()
            .disableHtmlEscaping().create();

    private final Path folder;

    public JsonFileStore() {
        this(Paths.get(DATA_FOLDER));
    }

    public JsonFileStore(Path folder) {
        this.folder = folder;
    }

    @Override
    public String getName() {
        return "archivos JSON (carpeta \"" + folder + "\")";
    }

    @Override
    public boolean exists(String name) {
        return Files.exists(folder.resolve(name));
    }

    @Override
    public JsonElement read(String name) throws IOException {
        try (Reader reader = Files.newBufferedReader(folder.resolve(name), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        } catch (JsonParseException e) {
            throw new IOException(name + ": el JSON no es válido (" + e.getMessage() + ")", e);
        }
    }

    /**
     * Writes the JSON in a temporary file first and then replaces the old one,
     * so a failure in the middle never leaves a half-written file.
     */
    @Override
    public void write(String name, JsonElement data) throws IOException {
        Files.createDirectories(folder);
        Path file = folder.resolve(name);
        Path temporary = folder.resolve(name + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            GSON.toJson(data, writer);
        }
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
