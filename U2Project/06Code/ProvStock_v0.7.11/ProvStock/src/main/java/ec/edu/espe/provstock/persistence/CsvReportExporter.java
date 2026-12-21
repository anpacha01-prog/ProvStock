package ec.edu.espe.provstock.persistence;

import ec.edu.espe.provstock.model.Period;
import ec.edu.espe.provstock.model.Report;
import ec.edu.espe.provstock.utils.CsvWriter;
import ec.edu.espe.provstock.utils.Formats;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * UC-20: writes the seven reports as CSV files that can be opened with Excel.
 * The report classes only calculate their data; the CSV format is kept here,
 * so a change in the columns of a file changes only this class (SRP).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class CsvReportExporter {

    //CC-13: the milliseconds make the name unique even if two reports are made in the same second
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");
    private static final String[] EMPTY_ROW = {};

    /**
     * @return the path of the CSV file
     */
    public String export(Report report) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{report.getTitle()});
        if (report.getPeriod() != null) {
            rows.add(period(report.getPeriod()));
        }
        rows.add(generated(report.getGeneratedAt()));
        rows.add(EMPTY_ROW);
        rows.addAll(report.toRows());
        return write(report.getFileName(), rows);
    }

    /**
     * The dates of the period use the same format as the rest of the file (dd/mm/aaaa).
     */
    private String[] period(Period period) {
        return new String[]{"Desde", Formats.date(period.getStartDate()), "Hasta", Formats.date(period.getEndDate())};
    }

    private String[] generated(LocalDateTime generatedAt) {
        return new String[]{"Generado", Formats.dateTime(generatedAt)};
    }

    /**
     * CC-13, UML-05: the name has the date, time and milliseconds; if the file already
     * exists, a counter is added, so an old report is never replaced.
     */
    String createFileName(String baseName) {
        String name = CsvWriter.REPORTS_FOLDER + File.separator + baseName + "_"
                + LocalDateTime.now().format(FILE_DATE);
        String fileName = name + ".csv";
        int counter = 2;
        while (new File(fileName).exists()) {
            fileName = name + "_" + counter + ".csv";
            counter++;
        }
        return fileName;
    }

    private String write(String baseName, List<String[]> rows) {
        String fileName = createFileName(baseName);
        try {
            CsvWriter.write(fileName, rows);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear el CSV: " + e.getMessage(), e);
        }
        return new File(fileName).getAbsolutePath();
    }
}
