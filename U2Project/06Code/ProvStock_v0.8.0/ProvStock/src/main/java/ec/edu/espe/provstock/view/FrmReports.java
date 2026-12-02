package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.utils.Formats;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Scanner;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/**
 * UC-19 Generate reports, which includes UC-20 Export report to CSV. The window reuses
 * the seven reports of ReportMenu: it gives it the dates typed by the user and shows
 * the text of the report. Each report is also saved as a CSV file in the "reports" folder.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmReports extends JDialog {

    private static final String[] REPORTS = {"Reporte de ventas", "Reporte de inventario",
        "Reporte de compras por proveedor", "Reporte de productos sin movimiento", "Reporte de ventas por vendedor",
        "Reporte de clientes frecuentes", "Reporte de rentabilidad por producto"};
    private static final int INVENTORY_REPORT = 1;
    private static final String SAVED_TEXT = "Reporte CSV guardado en: ";

    private final AppContext context;

    private JComboBox<String> cmbReport;
    private JTextField txtFrom;
    private JTextField txtTo;
    private JTextArea txaReport;
    private JLabel lblCsv;
    private JButton btnOpenCsv;
    private String lastCsvPath;

    public FrmReports(Frame owner, AppContext context) {
        super(owner, true);
        this.context = context;
        context.getAccessManager().requirePermission(Role.GENERATE_REPORTS);
        initComponents();
    }

    private void initComponents() {
        setTitle("Generar reportes");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel pnlHeader = SwingSupport.createHeader("Reportes",
                "Se leen los datos de los archivos JSON y cada reporte se guarda en CSV (carpeta reports)");

        cmbReport = new JComboBox<>(REPORTS);
        cmbReport.addActionListener(evt -> cmbReportActionPerformed());
        LocalDate today = LocalDate.now();
        txtFrom = new JTextField(Formats.date(today.withDayOfMonth(1)), 8);
        txtTo = new JTextField(Formats.date(today), 8);
        JButton btnGenerate = SwingSupport.createPrimaryButton("Generar reporte y CSV");
        btnGenerate.addActionListener(evt -> btnGenerateActionPerformed());

        JPanel pnlOptions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pnlOptions.setBorder(BorderFactory.createTitledBorder("Reporte y periodo (dd/mm/aaaa)"));
        pnlOptions.add(new JLabel("Reporte:"));
        pnlOptions.add(cmbReport);
        pnlOptions.add(new JLabel("Desde:"));
        pnlOptions.add(txtFrom);
        pnlOptions.add(new JLabel("Hasta:"));
        pnlOptions.add(txtTo);
        pnlOptions.add(btnGenerate);

        txaReport = new JTextArea(24, 100);
        txaReport.setEditable(false);
        txaReport.setFont(SwingSupport.MONOSPACED_FONT);
        txaReport.setText("Elija un reporte y presione \"Generar reporte y CSV\".");

        lblCsv = new JLabel(" ");
        lblCsv.setForeground(SwingSupport.SUCCESS);
        lblCsv.setFont(SwingSupport.LABEL_FONT);
        btnOpenCsv = SwingSupport.createButton("Abrir CSV");
        btnOpenCsv.setEnabled(false);
        btnOpenCsv.addActionListener(evt -> btnOpenCsvActionPerformed());
        JPanel pnlCsv = new JPanel(new BorderLayout(8, 0));
        pnlCsv.add(lblCsv, BorderLayout.CENTER);
        pnlCsv.add(btnOpenCsv, BorderLayout.EAST);

        JPanel pnlBody = new JPanel(new BorderLayout(0, 8));
        pnlBody.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));
        pnlBody.add(pnlOptions, BorderLayout.NORTH);
        pnlBody.add(SwingSupport.scroll(txaReport, 900, 400), BorderLayout.CENTER);
        pnlBody.add(pnlCsv, BorderLayout.SOUTH);

        JButton btnClose = SwingSupport.createButton("Cerrar");
        btnClose.addActionListener(evt -> dispose());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlHeader, BorderLayout.NORTH);
        getContentPane().add(pnlBody, BorderLayout.CENTER);
        getContentPane().add(SwingSupport.createButtonBar(btnClose), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(getOwner());
    }

    /**
     * The inventory report has no period.
     */
    private void cmbReportActionPerformed() {
        boolean hasPeriod = cmbReport.getSelectedIndex() != INVENTORY_REPORT;
        txtFrom.setEnabled(hasPeriod);
        txtTo.setEnabled(hasPeriod);
    }

    private void btnGenerateActionPerformed() {
        int option = cmbReport.getSelectedIndex() + 1;
        String answers = "";
        if (option - 1 != INVENTORY_REPORT) {
            //the dates are checked here, so ReportMenu always receives valid dates
            if (!SwingSupport.runSafely(this, () -> {
                LocalDate from = SwingSupport.toDate(txtFrom.getText(), "Desde");
                LocalDate to = SwingSupport.toDate(txtTo.getText(), "Hasta");
                if (from.isAfter(to)) {
                    throw new IllegalArgumentException("La fecha \"Desde\" no puede ser posterior a \"Hasta\".");
                }
            })) {
                return;
            }
            answers = txtFrom.getText().trim() + "\n" + txtTo.getText().trim() + "\n";
        }
        String output = runReport(option, answers);
        txaReport.setText(output.isBlank() ? "El reporte no generó datos." : output);
        txaReport.setCaretPosition(0);
        lastCsvPath = findCsvPath(output);
        lblCsv.setText(lastCsvPath == null ? " " : "CSV guardado en: " + lastCsvPath);
        btnOpenCsv.setEnabled(lastCsvPath != null);
        if (output.contains("Error")) {
            SwingSupport.showError(this, output.trim());
        }
    }

    /**
     * Runs the report of ReportMenu and keeps what it prints, to show it in the window.
     */
    private String runReport(int option, String answers) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream console = System.out;
        try (PrintStream capture = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            InputReader input = new InputReader(new Scanner(answers));
            new ReportMenu(context, new ConsoleHelper(context), input).generateReport(option);
        } finally {
            System.setOut(console);
        }
        //the questions "Desde (dd/mm/aaaa): " are not part of the report
        return buffer.toString(StandardCharsets.UTF_8).replaceAll("(Desde|Hasta) \\(dd/mm/aaaa\\): ", "").strip();
    }

    private String findCsvPath(String output) {
        for (String line : output.split("\\R")) {
            if (line.startsWith(SAVED_TEXT)) {
                return line.substring(SAVED_TEXT.length()).trim();
            }
        }
        return null;
    }

    private void btnOpenCsvActionPerformed() {
        try {
            Desktop.getDesktop().open(new File(lastCsvPath));
        } catch (IOException | UnsupportedOperationException | IllegalArgumentException e) {
            SwingSupport.showError(this, "No se pudo abrir el archivo: " + e.getMessage()
                    + "\nÁbralo desde la carpeta reports.");
        }
    }
}
