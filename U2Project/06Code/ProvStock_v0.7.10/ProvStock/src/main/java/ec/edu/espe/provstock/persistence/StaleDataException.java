package ec.edu.espe.provstock.persistence;

import java.io.IOException;

/**
 * The change could not be saved because another computer changed the same data first.
 * FileManager reads the database again, so this computer sees the current data.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class StaleDataException extends IOException {

    public StaleDataException(String message) {
        super(message);
    }

    public StaleDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
