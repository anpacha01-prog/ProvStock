package ec.edu.espe.provstock.persistence;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Reads the connection data of MongoDB Atlas from the file config.properties, in the folder
 * of the project. The file is NOT uploaded to GitHub (it is in .gitignore) because it has the
 * password of the database user; config.example.properties shows how to fill it.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class DatabaseConfig {

    public static final String FILE = "config.properties";
    private static final String DEFAULT_DATABASE = "provstock";

    private final String uri;
    private final String databaseName;

    public DatabaseConfig(String uri, String databaseName) {
        this.uri = uri;
        this.databaseName = databaseName;
    }

    /**
     * @throws IOException if the file does not exist or the password was not written
     */
    public static DatabaseConfig load() throws IOException {
        return load(Paths.get(FILE));
    }

    public static DatabaseConfig load(Path file) throws IOException {
        if (!Files.exists(file)) {
            throw new IOException("no existe el archivo " + file.toAbsolutePath()
                    + ". Copie config.example.properties con el nombre " + FILE + " y escriba los datos de la conexión.");
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        String uri = properties.getProperty("mongodb.uri", "").trim();
        if (uri.isEmpty()) {
            throw new IOException("falta mongodb.uri en " + FILE + ".");
        }
        if (uri.contains("<")) {
            throw new IOException("en " + FILE + " reemplace <db_user>, <db_password> y <cluster_host> por los datos "
                    + "de su base.");
        }
        String databaseName = properties.getProperty("mongodb.database", DEFAULT_DATABASE).trim();
        return new DatabaseConfig(uri, databaseName.isEmpty() ? DEFAULT_DATABASE : databaseName);
    }

    public String getUri() {
        return uri;
    }

    public String getDatabaseName() {
        return databaseName;
    }
}
