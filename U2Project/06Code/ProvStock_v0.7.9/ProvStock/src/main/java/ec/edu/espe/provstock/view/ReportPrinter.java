package ec.edu.espe.provstock.view;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import javax.swing.JTable;

/**
 * Prints a report (UC-19): every page has the logo of ProvStock (the cube), the name of the
 * report, the period and the key figures; under them goes the JTable, divided in pages by Swing
 * (JTable.getPrintable), and at the bottom the page number. In the print window the user can
 * choose a printer or "Microsoft Print to PDF" to save the report as a PDF file.
 * Each page is first drawn on an image (216 dpi) and then the image is printed: so the page is
 * the same on paper as on the screen (some printers lose the spaces of the fonts), and the
 * margins are always at least half an inch.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ReportPrinter implements Printable {

    private static final int HEADER_HEIGHT = 96;
    private static final int FOOTER_HEIGHT = 22;
    private static final int LOGO_SIZE = 46;
    private static final double MINIMUM_MARGIN = 36;   //half an inch, in points
    private static final double SCALE = 3;              //72 x 3 = 216 dpi

    private final ReportTable report;
    private final Printable tablePages;
    private final CubeIcon logo = new CubeIcon(Cube3D.logo(), LOGO_SIZE);

    public ReportPrinter(ReportTable report, JTable table) {
        this.report = report;
        this.tablePages = table.getPrintable(JTable.PrintMode.FIT_WIDTH, null, null);
    }

    /**
     * Opens the print window of the system; returns false if the user cancels it.
     */
    public boolean print(String jobName) throws PrinterException {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(jobName);
        job.setPrintable(this);
        if (!job.printDialog()) {
            return false;
        }
        job.print();
        return true;
    }

    @Override
    public int print(Graphics graphics, PageFormat page, int pageIndex) throws PrinterException {
        Margins margins = new Margins(page);
        BufferedImage image = new BufferedImage((int) Math.ceil(page.getWidth() * SCALE),
                (int) Math.ceil(page.getHeight() * SCALE), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.scale(SCALE, SCALE);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Graphics2D table = (Graphics2D) g2.create();
        int result = tablePages.print(table, new TablePage(page, margins), pageIndex);
        table.dispose();
        if (result == PAGE_EXISTS) {
            paintHeader(g2, margins);
            paintFooter(g2, margins, pageIndex + 1);
            ((Graphics2D) graphics).drawImage(image, AffineTransform.getScaleInstance(1 / SCALE, 1 / SCALE), null);
        }
        g2.dispose();
        return result;
    }

    private void paintHeader(Graphics2D g2, Margins margins) {
        int left = (int) margins.left;
        int top = (int) margins.top;
        int width = (int) margins.width;
        logo.paintIcon(null, g2, left, top);
        int textLeft = left + LOGO_SIZE + 12;
        g2.setColor(SwingSupport.INK);
        g2.setFont(new Font(SwingSupport.TITLE_FAMILY, Font.BOLD, 15));
        g2.drawString("ProvStock", textLeft, top + 17);
        g2.setColor(SwingSupport.MUTED);
        g2.setFont(new Font(SwingSupport.TEXT_FAMILY, Font.PLAIN, 8));
        g2.drawString("Prov&Tec Materiales Eléctricos · ByteWorks – ESPE", textLeft, top + 29);
        g2.setColor(SwingSupport.INK);
        g2.setFont(new Font(SwingSupport.TITLE_FAMILY, Font.BOLD, 13));
        g2.drawString(report.getTitle(), textLeft, top + 46);
        g2.setColor(SwingSupport.MUTED);
        g2.setFont(new Font(SwingSupport.MONO_FAMILY, Font.PLAIN, 7));
        g2.drawString(report.getPeriod(), textLeft, top + 57);
        paintFigures(g2, left, top + 66, width);
        g2.setColor(SwingSupport.ACCENT);
        g2.fillRect(left, top + HEADER_HEIGHT - 8, width, 2);
    }

    private void paintFooter(Graphics2D g2, Margins margins, int number) {
        int left = (int) margins.left;
        int width = (int) margins.width;
        int bottom = (int) (margins.top + margins.height);
        g2.setColor(SwingSupport.LINE);
        g2.drawLine(left, bottom - 14, left + width, bottom - 14);
        g2.setColor(SwingSupport.MUTED);
        g2.setFont(new Font(SwingSupport.TEXT_FAMILY, Font.PLAIN, 7));
        g2.drawString("ProvStock v" + SwingSupport.VERSION + " · Prov&Tec · ByteWorks – ESPE", left, bottom - 3);
        String text = "Página " + number;
        g2.drawString(text, left + width - g2.getFontMetrics().stringWidth(text), bottom - 3);
    }

    /**
     * The three key figures of the report, side by side.
     */
    private void paintFigures(Graphics2D g2, int left, int top, int width) {
        int column = width / 3;
        for (int i = 0; i < 3; i++) {
            if (report.getFigureTitle(i) == null) {
                continue;
            }
            int x = left + i * column;
            g2.setColor(SwingSupport.MUTED);
            g2.setFont(new Font(SwingSupport.TEXT_FAMILY, Font.PLAIN, 7));
            g2.drawString(report.getFigureTitle(i), x, top + 6);
            g2.setColor(SwingSupport.INK);
            g2.setFont(new Font(SwingSupport.MONO_FAMILY, Font.BOLD, 10));
            FontMetrics metrics = g2.getFontMetrics();
            g2.drawString(fit(report.getFigure(i), metrics, column - 8), x, top + 18);
        }
    }

    private static String fit(String text, FontMetrics metrics, int width) {
        String result = text;
        while (result.length() > 1 && metrics.stringWidth(result) > width) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    /**
     * The part of the page where the report is drawn: the printable area of the printer, but
     * never closer than half an inch to the border of the paper.
     */
    private static class Margins {

        private final double left;
        private final double top;
        private final double width;
        private final double height;

        Margins(PageFormat page) {
            left = Math.max(page.getImageableX(), MINIMUM_MARGIN);
            top = Math.max(page.getImageableY(), MINIMUM_MARGIN);
            double right = Math.min(page.getImageableX() + page.getImageableWidth(), page.getWidth() - MINIMUM_MARGIN);
            double bottom = Math.min(page.getImageableY() + page.getImageableHeight(),
                    page.getHeight() - MINIMUM_MARGIN);
            width = right - left;
            height = bottom - top;
        }
    }

    /**
     * The same page, but the table goes between the header and the footer.
     */
    private static class TablePage extends PageFormat {

        private final Margins margins;

        TablePage(PageFormat page, Margins margins) {
            this.margins = margins;
            setOrientation(page.getOrientation());
            setPaper(page.getPaper());
        }

        @Override
        public double getImageableX() {
            return margins.left;
        }

        @Override
        public double getImageableY() {
            return margins.top + HEADER_HEIGHT;
        }

        @Override
        public double getImageableWidth() {
            return margins.width;
        }

        @Override
        public double getImageableHeight() {
            return margins.height - HEADER_HEIGHT - FOOTER_HEIGHT;
        }
    }
}
