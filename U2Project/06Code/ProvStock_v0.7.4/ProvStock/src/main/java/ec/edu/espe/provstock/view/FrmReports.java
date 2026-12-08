package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.utils.Formats;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.print.PrinterException;
import java.time.LocalDate;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

/**
 * UC-19 Generate reports and UC-20 Export report (RF09), as a JFrame Form. Only the owner opens
 * it (permission GENERATE_REPORTS).
 * 1. Choose one of the seven reports and the period (the inventory report does not use dates).
 * 2. Generar: ReportGenerator makes the report and ReportTableBuilder turns it into the table,
 *    with the rows of totals and three key figures.
 * 3. Imprimir / PDF: ReportPrinter prints the table with the logo of ProvStock on every page;
 *    with "Microsoft Print to PDF" it is saved as a PDF file.
 * 4. Exportar CSV: CsvReportExporter saves the report in the "reports" folder.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmReports extends javax.swing.JFrame {

    private final AppContext context;
    private final ReportTableBuilder builder;
    private ReportTable report;

    /**
     * Creates new form FrmReports
     */
    public FrmReports(AppContext context) {
        this.context = context;
        this.builder = new ReportTableBuilder(context.getReportGenerator());
        context.getAccessManager().requirePermission(Role.GENERATE_REPORTS);
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        cmbReportType.setModel(new DefaultComboBoxModel<>(ReportTableBuilder.REPORTS));
        LocalDate today = LocalDate.now();
        txtStartDate.setText(Formats.date(today.withDayOfMonth(1)));
        txtEndDate.setText(Formats.date(today));
        prepareTable();
        updateFilters();
        enableOutput(false);
        getRootPane().setDefaultButton(btnGenerate);
    }

    private void prepareTable() {
        tblReport.setRowHeight(26);
        tblReport.setShowVerticalLines(false);
        tblReport.setGridColor(new Color(0xE6, 0xE6, 0xE6));
        tblReport.getTableHeader().setReorderingAllowed(false);
        tblReport.setDefaultRenderer(Object.class, new ReportRenderer());
        scrReport.getViewport().setBackground(Color.WHITE);
    }

    /**
     * The inventory report shows the stock of today: it does not use the dates.
     */
    private void updateFilters() {
        int selected = cmbReportType.getSelectedIndex();
        boolean usesDates = selected != ReportTableBuilder.INVENTORY;
        txtStartDate.setEnabled(usesDates);
        txtEndDate.setEnabled(usesDates);
        lblDescription.setText("<html>" + ReportTableBuilder.getDescription(Math.max(0, selected)) + "</html>");
    }

    private void generate() {
        SwingSupport.runSafely(this, () -> {
            int selected = cmbReportType.getSelectedIndex();
            LocalDate start = null;
            LocalDate end = null;
            if (selected != ReportTableBuilder.INVENTORY) {
                start = SwingSupport.toDate(txtStartDate.getText(), "Desde");
                end = SwingSupport.toDate(txtEndDate.getText(), "Hasta");
            }
            showReport(builder.build(selected, start, end));
        });
    }

    private void showReport(ReportTable newReport) {
        report = newReport;
        lblReportTitle.setText(report.getTitle());
        lblPeriod.setText(report.getPeriod());
        JLabel[] titles = {lblFigure1Title, lblFigure2Title, lblFigure3Title};
        JLabel[] figures = {lblFigure1, lblFigure2, lblFigure3};
        for (int i = 0; i < titles.length; i++) {
            titles[i].setText(report.getFigureTitle(i));
            figures[i].setText(report.getFigure(i));
        }
        tblReport.setModel(report.toTableModel());
        fitColumns();
        lblNote.setText(report.getNote());
        int rows = report.getDataRowCount();
        lblRows.setText(rows == 0 ? "Sin datos en el periodo." : rows + (rows == 1 ? " fila" : " filas") + " de datos");
        enableOutput(true);
    }

    /**
     * Each column gets the width of its longest text; the table then fills the window keeping
     * those proportions (on paper too).
     */
    private void fitColumns() {
        TableColumnModel columns = tblReport.getColumnModel();
        for (int column = 0; column < columns.getColumnCount(); column++) {
            TableColumn tableColumn = columns.getColumn(column);
            Component header = tblReport.getTableHeader().getDefaultRenderer().getTableCellRendererComponent(
                    tblReport, tableColumn.getHeaderValue(), false, false, -1, column);
            int width = header.getPreferredSize().width;
            for (int row = 0; row < tblReport.getRowCount(); row++) {
                Component cell = tblReport.prepareRenderer(tblReport.getCellRenderer(row, column), row, column);
                width = Math.max(width, cell.getPreferredSize().width);
            }
            tableColumn.setPreferredWidth(width + 14);
        }
    }

    private void enableOutput(boolean enabled) {
        btnPrint.setEnabled(enabled);
        btnExportCsv.setEnabled(enabled);
    }

    /**
     * Opens the print window; to get a PDF, choose "Microsoft Print to PDF".
     */
    private void printReport() {
        if (report == null) {
            return;
        }
        SwingSupport.runSafely(this, () -> {
            try {
                if (new ReportPrinter(report, tblReport).print("ProvStock - " + report.getTitle())) {
                    SwingSupport.showInfo(this, "Reporte enviado a la impresora.\n"
                            + "Si eligió \"Microsoft Print to PDF\", el PDF quedó donde lo guardó.");
                }
            } catch (PrinterException e) {
                throw new IllegalStateException("No se pudo imprimir: " + e.getMessage(), e);
            }
        });
    }

    private void exportCsv() {
        if (report == null) {
            return;
        }
        SwingSupport.runSafely(this, () -> SwingSupport.showInfo(this, "Reporte CSV guardado en:\n"
                + report.exportCsv()));
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlHeader = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        lblCode = new javax.swing.JLabel();
        pnlAccent = new javax.swing.JPanel();
        lblReportType = new javax.swing.JLabel();
        cmbReportType = new javax.swing.JComboBox<>();
        lblStartDate = new javax.swing.JLabel();
        txtStartDate = new javax.swing.JTextField();
        lblEndDate = new javax.swing.JLabel();
        txtEndDate = new javax.swing.JTextField();
        btnGenerate = new javax.swing.JButton();
        lblDescription = new javax.swing.JLabel();
        lblReportTitle = new javax.swing.JLabel();
        lblPeriod = new javax.swing.JLabel();
        pnlFigures = new javax.swing.JPanel();
        pnlFigure1 = new javax.swing.JPanel();
        lblFigure1Title = new javax.swing.JLabel();
        lblFigure1 = new javax.swing.JLabel();
        pnlFigure2 = new javax.swing.JPanel();
        lblFigure2Title = new javax.swing.JLabel();
        lblFigure2 = new javax.swing.JLabel();
        pnlFigure3 = new javax.swing.JPanel();
        lblFigure3Title = new javax.swing.JLabel();
        lblFigure3 = new javax.swing.JLabel();
        scrReport = new javax.swing.JScrollPane();
        tblReport = new javax.swing.JTable();
        lblNote = new javax.swing.JLabel();
        lblRows = new javax.swing.JLabel();
        btnExportCsv = new javax.swing.JButton();
        btnPrint = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Reportes");

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Reportes");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Siete reportes en tabla · imprimir o guardar en PDF · CSV");

        lblCode.setFont(new java.awt.Font("JetBrains Mono", 1, 15)); // NOI18N
        lblCode.setForeground(new java.awt.Color(234, 88, 12));
        lblCode.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblCode.setText("RF09");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 500, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 600, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 700, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 400, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(800, 800, 800)
                .addComponent(lblCode, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 20, Short.MAX_VALUE))
        );
        pnlHeaderLayout.setVerticalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(6, 6, 6)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 24, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(36, 36, 36)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 6, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblCode, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
        );

        pnlAccent.setBackground(new java.awt.Color(234, 88, 12));

        javax.swing.GroupLayout pnlAccentLayout = new javax.swing.GroupLayout(pnlAccent);
        pnlAccent.setLayout(pnlAccentLayout);
        pnlAccentLayout.setHorizontalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1120, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 3, Short.MAX_VALUE)
        );

        lblReportType.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblReportType.setForeground(new java.awt.Color(82, 82, 82));
        lblReportType.setText("Reporte");

        cmbReportType.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbReportTypeActionPerformed(evt);
            }
        });

        lblStartDate.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblStartDate.setForeground(new java.awt.Color(82, 82, 82));
        lblStartDate.setText("Desde (dd/mm/aaaa)");

        txtStartDate.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtStartDate.setText("");
        txtStartDate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtStartDateActionPerformed(evt);
            }
        });

        lblEndDate.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblEndDate.setForeground(new java.awt.Color(82, 82, 82));
        lblEndDate.setText("Hasta (dd/mm/aaaa)");

        txtEndDate.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtEndDate.setText("");
        txtEndDate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtEndDateActionPerformed(evt);
            }
        });

        btnGenerate.setBackground(new java.awt.Color(17, 17, 17));
        btnGenerate.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        btnGenerate.setForeground(new java.awt.Color(255, 255, 255));
        btnGenerate.setText("Generar");
        btnGenerate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGenerateActionPerformed(evt);
            }
        });

        lblDescription.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblDescription.setForeground(new java.awt.Color(82, 82, 82));
        lblDescription.setText("");

        lblReportTitle.setFont(new java.awt.Font("Space Grotesk", 1, 18)); // NOI18N
        lblReportTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblReportTitle.setText("Seleccione un reporte y presione Generar");

        lblPeriod.setFont(new java.awt.Font("JetBrains Mono", 0, 12)); // NOI18N
        lblPeriod.setForeground(new java.awt.Color(82, 82, 82));
        lblPeriod.setText(" ");

        pnlFigures.setBackground(new java.awt.Color(234, 234, 234));
        pnlFigure1.setBackground(new java.awt.Color(255, 255, 255));
        lblFigure1Title.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblFigure1Title.setForeground(new java.awt.Color(82, 82, 82));
        lblFigure1Title.setText("—");

        lblFigure1.setFont(new java.awt.Font("JetBrains Mono", 1, 20)); // NOI18N
        lblFigure1.setForeground(new java.awt.Color(17, 17, 17));
        lblFigure1.setText("—");


        javax.swing.GroupLayout pnlFigure1Layout = new javax.swing.GroupLayout(pnlFigure1);
        pnlFigure1.setLayout(pnlFigure1Layout);
        pnlFigure1Layout.setHorizontalGroup(
            pnlFigure1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFigure1Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblFigure1Title, javax.swing.GroupLayout.PREFERRED_SIZE, 320, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 22, Short.MAX_VALUE))
            .addGroup(pnlFigure1Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblFigure1, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );
        pnlFigure1Layout.setVerticalGroup(
            pnlFigure1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFigure1Layout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(lblFigure1Title, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 36, Short.MAX_VALUE))
            .addGroup(pnlFigure1Layout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(lblFigure1, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 6, Short.MAX_VALUE))
        );

        pnlFigure2.setBackground(new java.awt.Color(255, 255, 255));
        lblFigure2Title.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblFigure2Title.setForeground(new java.awt.Color(82, 82, 82));
        lblFigure2Title.setText("—");

        lblFigure2.setFont(new java.awt.Font("JetBrains Mono", 1, 20)); // NOI18N
        lblFigure2.setForeground(new java.awt.Color(17, 17, 17));
        lblFigure2.setText("—");


        javax.swing.GroupLayout pnlFigure2Layout = new javax.swing.GroupLayout(pnlFigure2);
        pnlFigure2.setLayout(pnlFigure2Layout);
        pnlFigure2Layout.setHorizontalGroup(
            pnlFigure2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFigure2Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblFigure2Title, javax.swing.GroupLayout.PREFERRED_SIZE, 320, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 22, Short.MAX_VALUE))
            .addGroup(pnlFigure2Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblFigure2, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );
        pnlFigure2Layout.setVerticalGroup(
            pnlFigure2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFigure2Layout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(lblFigure2Title, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 36, Short.MAX_VALUE))
            .addGroup(pnlFigure2Layout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(lblFigure2, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 6, Short.MAX_VALUE))
        );

        pnlFigure3.setBackground(new java.awt.Color(255, 255, 255));
        lblFigure3Title.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblFigure3Title.setForeground(new java.awt.Color(82, 82, 82));
        lblFigure3Title.setText("—");

        lblFigure3.setFont(new java.awt.Font("JetBrains Mono", 1, 20)); // NOI18N
        lblFigure3.setForeground(new java.awt.Color(17, 17, 17));
        lblFigure3.setText("—");


        javax.swing.GroupLayout pnlFigure3Layout = new javax.swing.GroupLayout(pnlFigure3);
        pnlFigure3.setLayout(pnlFigure3Layout);
        pnlFigure3Layout.setHorizontalGroup(
            pnlFigure3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFigure3Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblFigure3Title, javax.swing.GroupLayout.PREFERRED_SIZE, 320, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 22, Short.MAX_VALUE))
            .addGroup(pnlFigure3Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblFigure3, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );
        pnlFigure3Layout.setVerticalGroup(
            pnlFigure3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFigure3Layout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(lblFigure3Title, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 36, Short.MAX_VALUE))
            .addGroup(pnlFigure3Layout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(lblFigure3, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 6, Short.MAX_VALUE))
        );


        javax.swing.GroupLayout pnlFiguresLayout = new javax.swing.GroupLayout(pnlFigures);
        pnlFigures.setLayout(pnlFiguresLayout);
        pnlFiguresLayout.setHorizontalGroup(
            pnlFiguresLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFiguresLayout.createSequentialGroup()
                .addComponent(pnlFigure1, javax.swing.GroupLayout.PREFERRED_SIZE, 356, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 732, Short.MAX_VALUE))
            .addGroup(pnlFiguresLayout.createSequentialGroup()
                .addGap(366, 366, 366)
                .addComponent(pnlFigure2, javax.swing.GroupLayout.PREFERRED_SIZE, 356, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 366, Short.MAX_VALUE))
            .addGroup(pnlFiguresLayout.createSequentialGroup()
                .addGap(732, 732, 732)
                .addComponent(pnlFigure3, javax.swing.GroupLayout.PREFERRED_SIZE, 356, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        pnlFiguresLayout.setVerticalGroup(
            pnlFiguresLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFiguresLayout.createSequentialGroup()
                .addComponent(pnlFigure1, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(pnlFiguresLayout.createSequentialGroup()
                .addComponent(pnlFigure2, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(pnlFiguresLayout.createSequentialGroup()
                .addComponent(pnlFigure3, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );

        tblReport.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Reporte"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrReport.setViewportView(tblReport);

        lblNote.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblNote.setForeground(new java.awt.Color(82, 82, 82));
        lblNote.setText(" ");

        lblRows.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblRows.setForeground(new java.awt.Color(82, 82, 82));
        lblRows.setText(" ");

        btnExportCsv.setText("Exportar CSV");
        btnExportCsv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnExportCsvActionPerformed(evt);
            }
        });

        btnPrint.setBackground(new java.awt.Color(234, 88, 12));
        btnPrint.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        btnPrint.setForeground(new java.awt.Color(255, 255, 255));
        btnPrint.setText("Imprimir / PDF");
        btnPrint.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrintActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 1120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 1120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblReportType, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 774, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(cmbReportType, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 774, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(362, 362, 362)
                .addComponent(lblStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 618, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(362, 362, 362)
                .addComponent(txtStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 618, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(514, 514, 514)
                .addComponent(lblEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 466, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(514, 514, 514)
                .addComponent(txtEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 466, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(666, 666, 666)
                .addComponent(btnGenerate, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 314, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(822, 822, 822)
                .addComponent(lblDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 282, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblReportTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 760, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 344, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblPeriod, javax.swing.GroupLayout.PREFERRED_SIZE, 900, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 204, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(pnlFigures, javax.swing.GroupLayout.PREFERRED_SIZE, 1088, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrReport, javax.swing.GroupLayout.PREFERRED_SIZE, 1088, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblNote, javax.swing.GroupLayout.PREFERRED_SIZE, 700, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 404, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblRows, javax.swing.GroupLayout.PREFERRED_SIZE, 700, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 404, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(744, 744, 744)
                .addComponent(btnExportCsv, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 206, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(924, 924, 924)
                .addComponent(btnPrint, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 620, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(60, 60, 60)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 3, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 617, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(lblReportType, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 586, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(cmbReportType, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 554, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(lblStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 586, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(txtStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 554, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(76, 76, 76)
                .addComponent(lblEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 586, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(txtEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 554, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(btnGenerate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 554, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(96, 96, 96)
                .addComponent(lblDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 554, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(140, 140, 140)
                .addComponent(lblReportTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 512, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(168, 168, 168)
                .addComponent(lblPeriod, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 494, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(194, 194, 194)
                .addComponent(pnlFigures, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 422, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(270, 270, 270)
                .addComponent(scrReport, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 80, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(606, 606, 606)
                .addComponent(lblNote, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 56, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(626, 626, 626)
                .addComponent(lblRows, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 36, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(616, 616, 616)
                .addComponent(btnExportCsv, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 28, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(616, 616, 616)
                .addComponent(btnPrint, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 28, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbReportTypeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbReportTypeActionPerformed
        updateFilters();
    }//GEN-LAST:event_cmbReportTypeActionPerformed

    private void txtStartDateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtStartDateActionPerformed
        txtEndDate.requestFocusInWindow();
    }//GEN-LAST:event_txtStartDateActionPerformed

    private void txtEndDateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtEndDateActionPerformed
        generate();
    }//GEN-LAST:event_txtEndDateActionPerformed

    private void btnGenerateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenerateActionPerformed
        generate();
    }//GEN-LAST:event_btnGenerateActionPerformed

    private void btnExportCsvActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExportCsvActionPerformed
        exportCsv();
    }//GEN-LAST:event_btnExportCsvActionPerformed

    private void btnPrintActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrintActionPerformed
        printReport();
    }//GEN-LAST:event_btnPrintActionPerformed

    /**
     * Colors of the rows: ocher for low stock or voided sales, light gray and bold for the groups,
     * black with white letters for the totals. The numbers use JetBrains Mono, aligned right.
     */
    private class ReportRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            boolean mono = report != null && ReportTable.contains(report.getMonoColumns(), modelColumn);
            boolean right = report != null && ReportTable.contains(report.getRightColumns(), modelColumn);
            label.setFont(mono ? SwingSupport.MONOSPACED_FONT : table.getFont());
            label.setHorizontalAlignment(right ? SwingConstants.RIGHT : SwingConstants.LEFT);
            label.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 8, 0, 8));
            ReportTable.RowType type = report == null ? ReportTable.RowType.NORMAL
                    : report.getRowType(table.convertRowIndexToModel(row));
            if (type == ReportTable.RowType.TOTAL) {
                label.setBackground(SwingSupport.INK);
                label.setForeground(Color.WHITE);
                label.setFont(label.getFont().deriveFont(Font.BOLD));
            } else if (!isSelected) {
                label.setForeground(SwingSupport.INK);
                switch (type) {
                    case WARNING:
                        label.setBackground(SwingSupport.LOW_STOCK_ROW);
                        break;
                    case GROUP:
                        label.setBackground(new Color(0xF2, 0xF2, 0xF2));
                        label.setFont(label.getFont().deriveFont(Font.BOLD));
                        break;
                    default:
                        label.setBackground(Color.WHITE);
                }
            }
            return label;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnExportCsv;
    private javax.swing.JButton btnGenerate;
    private javax.swing.JButton btnPrint;
    private javax.swing.JComboBox<String> cmbReportType;
    private javax.swing.JLabel lblCode;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblEndDate;
    private javax.swing.JLabel lblFigure1;
    private javax.swing.JLabel lblFigure1Title;
    private javax.swing.JLabel lblFigure2;
    private javax.swing.JLabel lblFigure2Title;
    private javax.swing.JLabel lblFigure3;
    private javax.swing.JLabel lblFigure3Title;
    private javax.swing.JLabel lblNote;
    private javax.swing.JLabel lblPeriod;
    private javax.swing.JLabel lblReportTitle;
    private javax.swing.JLabel lblReportType;
    private javax.swing.JLabel lblRows;
    private javax.swing.JLabel lblStartDate;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlFigure1;
    private javax.swing.JPanel pnlFigure2;
    private javax.swing.JPanel pnlFigure3;
    private javax.swing.JPanel pnlFigures;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JScrollPane scrReport;
    private javax.swing.JTable tblReport;
    private javax.swing.JTextField txtEndDate;
    private javax.swing.JTextField txtStartDate;
    // End of variables declaration//GEN-END:variables
}
