package ec.edu.espe.provstock.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * What the seven reports have in common (RF09): they calculate their data with generate() and
 * they can give it as rows of text, so CsvReportExporter saves any report with only one method.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public interface Report {

    /**
     * Calculates the data and saves the date of generation.
     */
    void generate();

    LocalDateTime getGeneratedAt();

    /**
     * @return the dates of the report, or null if it shows the current moment (the inventory)
     */
    default Period getPeriod() {
        return null;
    }

    String getTitle();

    /**
     * @return the beginning of the name of its file, for example "reporte_ventas"
     */
    String getFileName();

    /**
     * @return the titles of the columns, the data and the totals; an empty row separates the totals
     */
    List<String[]> toRows();
}
