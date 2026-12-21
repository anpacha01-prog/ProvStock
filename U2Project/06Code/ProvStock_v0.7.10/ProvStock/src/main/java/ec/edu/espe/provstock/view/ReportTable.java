package ec.edu.espe.provstock.view;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.table.DefaultTableModel;

/**
 * A report ready to be shown in a JTable and printed: title, period, columns, rows, the rows of
 * totals, three key figures and a note. ReportTableBuilder fills it from the reports of the
 * model; FrmReports shows it and ReportPrinter prints it.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ReportTable {

    /**
     * Kind of row: it decides the color and the font of the row in the table and on paper.
     */
    public enum RowType {
        NORMAL, WARNING, GROUP, TOTAL
    }

    private final String title;
    private final String period;
    private final String[] columns;
    private final List<Object[]> rows = new ArrayList<>();
    private final List<RowType> types = new ArrayList<>();
    private final String[] figureTitles = new String[3];
    private final String[] figures = new String[3];
    private int[] rightColumns = {};
    private int[] monoColumns = {};
    private String note = "";
    private Supplier<String> csvExport;

    public ReportTable(String title, String period, String... columns) {
        this.title = title;
        this.period = period;
        this.columns = columns;
    }

    public ReportTable addRow(RowType type, Object... values) {
        rows.add(values);
        types.add(type);
        return this;
    }

    public ReportTable setFigure(int index, String figureTitle, String value) {
        figureTitles[index] = figureTitle;
        figures[index] = value;
        return this;
    }

    public ReportTable setRightColumns(int... rightColumns) {
        this.rightColumns = rightColumns;
        return this;
    }

    public ReportTable setMonoColumns(int... monoColumns) {
        this.monoColumns = monoColumns;
        return this;
    }

    public ReportTable setNote(String note) {
        this.note = note;
        return this;
    }

    /**
     * Model for the JTable (the cells can not be edited).
     */
    public DefaultTableModel toTableModel() {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Object[] row : rows) {
            model.addRow(row);
        }
        return model;
    }

    /**
     * Number of rows with data (without the rows of totals and groups).
     */
    public int getDataRowCount() {
        int count = 0;
        for (RowType type : types) {
            if (type == RowType.NORMAL || type == RowType.WARNING) {
                count++;
            }
        }
        return count;
    }

    public RowType getRowType(int row) {
        return row >= 0 && row < types.size() ? types.get(row) : RowType.NORMAL;
    }

    public static boolean contains(int[] values, int value) {
        for (int item : values) {
            if (item == value) {
                return true;
            }
        }
        return false;
    }

    public String getTitle() {
        return title;
    }

    public String getPeriod() {
        return period;
    }

    public String[] getColumns() {
        return columns;
    }

    public String getFigureTitle(int index) {
        return figureTitles[index];
    }

    public String getFigure(int index) {
        return figures[index];
    }

    public int[] getRightColumns() {
        return rightColumns;
    }

    public int[] getMonoColumns() {
        return monoColumns;
    }

    public String getNote() {
        return note;
    }

    /**
     * Saves the report as a CSV file (CsvReportExporter) and returns the path of the file.
     */
    public String exportCsv() {
        return csvExport.get();
    }

    public ReportTable setCsvExport(Supplier<String> csvExport) {
        this.csvExport = csvExport;
        return this;
    }
}
