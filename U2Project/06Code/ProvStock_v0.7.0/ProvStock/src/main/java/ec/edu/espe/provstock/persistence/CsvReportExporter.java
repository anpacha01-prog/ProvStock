package ec.edu.espe.provstock.persistence;

import ec.edu.espe.provstock.model.InventoryReport;
import ec.edu.espe.provstock.model.Period;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseReport;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SalesReport;
import ec.edu.espe.provstock.model.SlowMovingProductsReport;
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
 * UC-20: writes the reports as CSV files that can be opened with Excel.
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
    public String export(SalesReport report) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"REPORTE DE VENTAS"});
        rows.add(period(report.getPeriod()));
        rows.add(generated(report.getGeneratedAt()));
        rows.add(EMPTY_ROW);
        rows.add(new String[]{"Numero", "Fecha", "Cliente", "Identificacion", "Vendedor", "Forma de pago",
            "Subtotal", "IVA", "Total", "Estado"});
        for (Sale sale : report.getSales()) {
            rows.add(new String[]{String.valueOf(sale.getNumber()), Formats.dateTime(sale.getDateTime()),
                sale.getCustomer().getName(), sale.getCustomer().getIdentificationNumber(),
                sale.getRegisteredBy().getUsername(), sale.getPaymentMethod().getLabel(),
                CsvWriter.money(sale.getSubtotal()), CsvWriter.money(sale.getVatAmount()),
                CsvWriter.money(sale.getTotal()), sale.getStatus().getLabel()});
        }
        rows.add(EMPTY_ROW);
        rows.add(new String[]{"Ventas registradas (sin anuladas)", String.valueOf(report.getSalesCount())});
        rows.add(new String[]{"Total vendido", CsvWriter.money(report.getTotalSold())});
        rows.add(new String[]{"IVA recaudado", CsvWriter.money(report.getVatCollected())});
        return write("reporte_ventas", rows);
    }

    public String export(InventoryReport report) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"REPORTE DE INVENTARIO"});
        rows.add(generated(report.getGeneratedAt()));
        rows.add(EMPTY_ROW);
        rows.add(new String[]{"Codigo", "Producto", "Categoria", "Unidad", "Ubicacion", "Stock", "Stock minimo",
            "Costo", "Valor", "Stock bajo"});
        for (Product product : report.getProducts()) {
            rows.add(new String[]{product.getCode(), product.getName(), product.getCategory().getLabel(),
                product.getUnitOfMeasure().getLabel(), product.getLocation(),
                CsvWriter.number(product.getCurrentStock()), CsvWriter.number(product.getMinimumStock()),
                CsvWriter.money(product.getPurchaseCost()), CsvWriter.money(product.getStockValue()),
                product.isLowStock() ? "SI" : "NO"});
        }
        rows.add(EMPTY_ROW);
        rows.add(new String[]{"Productos", String.valueOf(report.getProducts().size())});
        rows.add(new String[]{"Productos con stock bajo", String.valueOf(report.getLowStockCount())});
        rows.add(new String[]{"Valor total del stock", CsvWriter.money(report.getTotalStockValue())});
        return write("reporte_inventario", rows);
    }

    public String export(PurchaseReport report) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"REPORTE DE COMPRAS POR PROVEEDOR"});
        rows.add(period(report.getPeriod()));
        rows.add(generated(report.getGeneratedAt()));
        rows.add(EMPTY_ROW);
        rows.add(new String[]{"Numero", "Fecha", "Proveedor", "RUC", "Factura", "Registrada por", "Total"});
        for (Purchase purchase : report.getPurchases()) {
            rows.add(new String[]{String.valueOf(purchase.getNumber()), Formats.dateTime(purchase.getDateTime()),
                purchase.getSupplier().getName(), purchase.getSupplier().getRuc(),
                purchase.getSupplierInvoiceNumber(), purchase.getRegisteredBy().getUsername(),
                CsvWriter.money(purchase.getTotal())});
        }
        rows.add(EMPTY_ROW);
        rows.add(new String[]{"Compras", String.valueOf(report.getPurchases().size())});
        rows.add(new String[]{"Costo total", CsvWriter.money(report.getTotalCost())});
        return write("reporte_compras", rows);
    }

    public String export(SlowMovingProductsReport report) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"REPORTE DE PRODUCTOS SIN MOVIMIENTO"});
        rows.add(period(report.getPeriod()));
        rows.add(generated(report.getGeneratedAt()));
        rows.add(EMPTY_ROW);
        rows.add(new String[]{"Codigo", "Producto", "Unidad", "Ubicacion", "Stock", "Valor"});
        List<Product> productsWithoutSales = report.getProductsWithoutSales();
        for (Product product : productsWithoutSales) {
            rows.add(new String[]{product.getCode(), product.getName(), product.getUnitOfMeasure().getLabel(),
                product.getLocation(), CsvWriter.number(product.getCurrentStock()),
                CsvWriter.money(product.getStockValue())});
        }
        rows.add(EMPTY_ROW);
        rows.add(new String[]{"Productos sin ventas", String.valueOf(productsWithoutSales.size())});
        rows.add(new String[]{"Valor inmovilizado", CsvWriter.money(report.getImmobilizedValue())});
        return write("reporte_sin_movimiento", rows);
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
