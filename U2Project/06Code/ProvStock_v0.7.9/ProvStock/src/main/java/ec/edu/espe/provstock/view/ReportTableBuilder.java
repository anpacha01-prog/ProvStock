package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.ReportGenerator;
import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.FrequentCustomersReport;
import ec.edu.espe.provstock.model.InventoryReport;
import ec.edu.espe.provstock.model.Period;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProfitabilityReport;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseReport;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SalesBySalespersonReport;
import ec.edu.espe.provstock.model.SalesReport;
import ec.edu.espe.provstock.model.SalesSummary;
import ec.edu.espe.provstock.model.SlowMovingProductsReport;
import ec.edu.espe.provstock.model.Supplier;
import ec.edu.espe.provstock.model.User;
import ec.edu.espe.provstock.persistence.CsvReportExporter;
import ec.edu.espe.provstock.utils.Formats;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * UC-19 Generate reports (RF09) in the windows: turns each of the seven reports of the model
 * into a ReportTable (columns, rows, totals and key figures). The reports are made by
 * ReportGenerator (controller) and only give data; this class only decides how they are shown,
 * like ReportMenu does for the console (CC-15).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ReportTableBuilder {

    /**
     * Names of the reports, in the order of the combo box of FrmReports.
     */
    public static final String[] REPORTS = {"Ventas", "Inventario", "Compras por proveedor",
        "Productos sin movimiento", "Ventas por vendedor", "Clientes frecuentes", "Rentabilidad por producto"};
    public static final int INVENTORY = 1;

    private static final String[] DESCRIPTIONS = {
        "Ventas del periodo, totales e IVA. Las anuladas no se suman.",
        "Stock actual de los productos activos y su valor. No usa fechas.",
        "Compras agrupadas por proveedor, con el total de cada uno.",
        "Productos que no se vendieron en el periodo: dinero parado.",
        "Número de ventas, total y ticket promedio de cada vendedor.",
        "Clientes registrados ordenados por lo que compraron.",
        "Ganancia y margen de cada producto vendido."};

    private final ReportGenerator reportGenerator;
    private final CsvReportExporter exporter = new CsvReportExporter();

    public ReportTableBuilder(ReportGenerator reportGenerator) {
        this.reportGenerator = reportGenerator;
    }

    public static String getDescription(int report) {
        return DESCRIPTIONS[report];
    }

    /**
     * @param report index in REPORTS
     * @param start first day (not used by the inventory report)
     * @param end last day
     */
    public ReportTable build(int report, LocalDate start, LocalDate end) {
        switch (report) {
            case 0:
                return sales(reportGenerator.generateSalesReport(start, end));
            case 1:
                return inventory(reportGenerator.generateInventoryReport());
            case 2:
                return purchases(reportGenerator.generatePurchaseReport(start, end));
            case 3:
                return slowMoving(reportGenerator.generateSlowMovingReport(start, end));
            case 4:
                return salespeople(reportGenerator.generateSalespersonReport(start, end));
            case 5:
                return frequentCustomers(reportGenerator.generateFrequentCustomersReport(start, end));
            case 6:
                return profitability(reportGenerator.generateProfitabilityReport(start, end));
            default:
                throw new IllegalArgumentException("Seleccione un reporte.");
        }
    }

    // =====================================================================
    // The seven reports
    // =====================================================================
    private ReportTable sales(SalesReport report) {
        ReportTable table = new ReportTable("Reporte de ventas", period(report.getPeriod(), report.getGeneratedAt()),
                "N.º", "Fecha", "Cliente", "Vendedor", "Pago", "Estado", "Subtotal", "IVA", "Total");
        for (Sale sale : report.getSales()) {
            table.addRow(sale.isVoided() ? ReportTable.RowType.WARNING : ReportTable.RowType.NORMAL,
                    String.format("%04d", sale.getNumber()), Formats.dateTime(sale.getDateTime()),
                    sale.getCustomer().getName(), sale.getRegisteredBy().getUsername(),
                    SwingSupport.label(sale.getPaymentMethod()), sale.getStatus().getLabel(),
                    SwingSupport.money(sale.getSubtotal()), SwingSupport.money(sale.getVatAmount()),
                    SwingSupport.money(sale.getTotal()));
        }
        table.addRow(ReportTable.RowType.TOTAL, "", "", "TOTAL", "", "", "", "",
                SwingSupport.money(report.getVatCollected()), SwingSupport.money(report.getTotalSold()));
        StringBuilder note = new StringBuilder("Más vendidos: ");
        int position = 1;
        for (Product product : report.getBestSellingProducts(3)) {
            note.append(position).append(". ").append(product.getName()).append(" (")
                    .append(SwingSupport.number(report.getQuantitySold(product))).append(' ')
                    .append(product.getUnitOfMeasure().getSymbol()).append(")   ");
            position++;
        }
        if (position == 1) {
            note.append("no hay ventas en el periodo.");
        }
        return table.setFigure(0, "Ventas registradas", String.valueOf(report.getSalesCount()))
                .setFigure(1, "Total vendido", SwingSupport.money(report.getTotalSold()))
                .setFigure(2, "IVA recaudado", SwingSupport.money(report.getVatCollected()))
                .setRightColumns(6, 7, 8).setMonoColumns(0, 1, 6, 7, 8).setNote(note.toString().trim())
                .setCsvExport(() -> exporter.export(report));
    }

    private ReportTable inventory(InventoryReport report) {
        ReportTable table = new ReportTable("Reporte de inventario", "Stock a la fecha · generado "
                + Formats.dateTime(report.getGeneratedAt()), "Código", "Producto", "Categoría", "Unidad", "Stock",
                "Mínimo", "Costo", "Valor", "Estado");
        for (Product product : report.getProducts()) {
            table.addRow(product.isLowStock() ? ReportTable.RowType.WARNING : ReportTable.RowType.NORMAL,
                    product.getCode(), product.getName(), SwingSupport.label(product.getCategory()),
                    product.getUnitOfMeasure().getSymbol(), SwingSupport.number(product.getCurrentStock()),
                    SwingSupport.number(product.getMinimumStock()), SwingSupport.money(product.getPurchaseCost()),
                    SwingSupport.money(product.getStockValue()), stockState(product));
        }
        table.addRow(ReportTable.RowType.TOTAL, "", "TOTAL", "", "", "", "", "",
                SwingSupport.money(report.getTotalStockValue()), "");
        return table.setFigure(0, "Productos activos", String.valueOf(report.getProducts().size()))
                .setFigure(1, "Con stock bajo", String.valueOf(report.getLowStockCount()))
                .setFigure(2, "Valor del stock", SwingSupport.money(report.getTotalStockValue()))
                .setRightColumns(4, 5, 6, 7).setMonoColumns(0, 4, 5, 6, 7)
                .setNote("Filas en ocre: stock igual o menor al mínimo. Valor = stock × costo de compra.")
                .setCsvExport(() -> exporter.export(report));
    }

    private ReportTable purchases(PurchaseReport report) {
        ReportTable table = new ReportTable("Reporte de compras por proveedor",
                period(report.getPeriod(), report.getGeneratedAt()), "Proveedor", "RUC", "N.º compra", "Fecha",
                "Factura", "Registrada por", "Total");
        for (Supplier supplier : report.getSuppliers()) {
            table.addRow(ReportTable.RowType.GROUP, supplier.getName(), supplier.getRuc(), "", "", "", "", "");
            for (Purchase purchase : report.getPurchasesOf(supplier)) {
                String invoice = purchase.getSupplierInvoiceNumber();
                table.addRow(ReportTable.RowType.NORMAL, "", "", String.format("%04d", purchase.getNumber()),
                        Formats.dateTime(purchase.getDateTime()), invoice == null || invoice.isEmpty() ? "-" : invoice,
                        purchase.getRegisteredBy().getUsername(), SwingSupport.money(purchase.getTotal()));
            }
            table.addRow(ReportTable.RowType.GROUP, "", "", "", "", "", "Total del proveedor",
                    SwingSupport.money(report.getTotalBySupplier(supplier)));
        }
        table.addRow(ReportTable.RowType.TOTAL, "TOTAL", "", "", "", "", "",
                SwingSupport.money(report.getTotalCost()));
        return table.setFigure(0, "Compras", String.valueOf(report.getPurchases().size()))
                .setFigure(1, "Proveedores", String.valueOf(report.getSuppliers().size()))
                .setFigure(2, "Costo total", SwingSupport.money(report.getTotalCost()))
                .setRightColumns(6).setMonoColumns(1, 2, 3, 6)
                .setNote("Cada proveedor tiene sus compras y su total.")
                .setCsvExport(() -> exporter.export(report));
    }

    private ReportTable slowMoving(SlowMovingProductsReport report) {
        ReportTable table = new ReportTable("Reporte de productos sin movimiento",
                period(report.getPeriod(), report.getGeneratedAt()), "Código", "Producto", "Unidad", "Ubicación",
                "Stock", "Valor");
        List<Product> products = report.getProductsWithoutSales();
        for (Product product : products) {
            table.addRow(ReportTable.RowType.NORMAL, product.getCode(), product.getName(),
                    product.getUnitOfMeasure().getSymbol(), TextFormat.location(product),
                    SwingSupport.number(product.getCurrentStock()), SwingSupport.money(product.getStockValue()));
        }
        table.addRow(ReportTable.RowType.TOTAL, "", "VALOR INMOVILIZADO", "", "", "",
                SwingSupport.money(report.getImmobilizedValue()));
        return table.setFigure(0, "Sin ventas", String.valueOf(products.size()))
                .setFigure(1, "Productos activos", String.valueOf(report.getProducts().size()))
                .setFigure(2, "Valor inmovilizado", SwingSupport.money(report.getImmobilizedValue()))
                .setRightColumns(4, 5).setMonoColumns(0, 4, 5)
                .setNote("Valor inmovilizado: dinero en productos que no se vendieron en el periodo.")
                .setCsvExport(() -> exporter.export(report));
    }

    private ReportTable salespeople(SalesBySalespersonReport report) {
        ReportTable table = new ReportTable("Reporte de ventas por vendedor",
                period(report.getPeriod(), report.getGeneratedAt()), "Usuario", "Nombre", "Ventas", "Total",
                "Ticket promedio", "Anuladas");
        for (User user : report.getSalespeople()) {
            addSummary(table, ReportTable.RowType.NORMAL, user.getUsername(), user.getFullName(),
                    report.getSummary(user));
        }
        SalesSummary total = report.getTotalSummary();
        addSummary(table, ReportTable.RowType.TOTAL, "TOTAL", "", total);
        return table.setFigure(0, "Vendedores", String.valueOf(report.getSalespeople().size()))
                .setFigure(1, "Ventas", String.valueOf(total.getSalesCount()))
                .setFigure(2, "Total vendido", SwingSupport.money(total.getTotal()))
                .setRightColumns(2, 3, 4, 5).setMonoColumns(2, 3, 4, 5)
                .setNote("Ticket promedio = total ÷ número de ventas. Las anuladas no se suman.")
                .setCsvExport(() -> exporter.export(report));
    }

    private void addSummary(ReportTable table, ReportTable.RowType type, String user, String name,
            SalesSummary summary) {
        table.addRow(type, user, name, String.valueOf(summary.getSalesCount()), SwingSupport.money(summary.getTotal()),
                SwingSupport.money(summary.getAverageTicket()), String.valueOf(summary.getVoidedCount()));
    }

    private ReportTable frequentCustomers(FrequentCustomersReport report) {
        ReportTable table = new ReportTable("Reporte de clientes frecuentes",
                period(report.getPeriod(), report.getGeneratedAt()), "#", "Cliente", "Identificación", "Compras",
                "Total", "Ticket promedio", "Última compra");
        int position = 1;
        for (Customer customer : report.getCustomers()) {
            SalesSummary summary = report.getSummary(customer);
            table.addRow(ReportTable.RowType.NORMAL, String.valueOf(position), customer.getName(),
                    customer.getIdentificationNumber(), String.valueOf(summary.getSalesCount()),
                    SwingSupport.money(summary.getTotal()), SwingSupport.money(summary.getAverageTicket()),
                    Formats.dateTime(summary.getLastSaleDateTime()));
            position++;
        }
        SalesSummary total = report.getTotalSummary();
        table.addRow(ReportTable.RowType.TOTAL, "", "TOTAL", "", String.valueOf(total.getSalesCount()),
                SwingSupport.money(total.getTotal()), SwingSupport.money(total.getAverageTicket()), "");
        return table.setFigure(0, "Clientes", String.valueOf(report.getCustomers().size()))
                .setFigure(1, "Compras", String.valueOf(total.getSalesCount()))
                .setFigure(2, "Total vendido", SwingSupport.money(total.getTotal()))
                .setRightColumns(0, 3, 4, 5).setMonoColumns(0, 2, 3, 4, 5, 6)
                .setNote("No incluye las ventas a Consumidor Final ni las ventas anuladas.")
                .setCsvExport(() -> exporter.export(report));
    }

    private ReportTable profitability(ProfitabilityReport report) {
        ReportTable table = new ReportTable("Reporte de rentabilidad por producto",
                period(report.getPeriod(), report.getGeneratedAt()), "Código", "Producto", "Cantidad", "Unidad",
                "Ingreso", "Costo", "Ganancia", "Margen");
        for (Product product : report.getProducts()) {
            table.addRow(ReportTable.RowType.NORMAL, product.getCode(), product.getName(),
                    SwingSupport.number(report.getQuantitySold(product)), product.getUnitOfMeasure().getSymbol(),
                    SwingSupport.money(report.getRevenue(product)), SwingSupport.money(report.getCost(product)),
                    SwingSupport.money(report.getProfit(product)), percent(report.getMargin(product)));
        }
        table.addRow(ReportTable.RowType.TOTAL, "", "TOTAL", "", "", SwingSupport.money(report.getTotalRevenue()),
                "", SwingSupport.money(report.getTotalProfit()), percent(report.getTotalMargin()));
        return table.setFigure(0, "Ingreso sin IVA", SwingSupport.money(report.getTotalRevenue()))
                .setFigure(1, "Ganancia", SwingSupport.money(report.getTotalProfit()))
                .setFigure(2, "Margen", percent(report.getTotalMargin()))
                .setRightColumns(2, 4, 5, 6, 7).setMonoColumns(0, 2, 4, 5, 6, 7)
                .setNote("Ganancia = unidades vendidas × (precio − costo del día de la venta).")
                .setCsvExport(() -> exporter.export(report));
    }

    // =====================================================================
    // Common parts
    // =====================================================================
    private static String period(Period period, LocalDateTime generatedAt) {
        return "Del " + Formats.date(period.getStartDate()) + " al " + Formats.date(period.getEndDate())
                + " · generado " + Formats.dateTime(generatedAt);
    }

    private static String stockState(Product product) {
        if (product.getCurrentStock() <= 0) {
            return "Agotado";
        }
        return product.isLowStock() ? "Bajo" : "Disponible";
    }

    private static String percent(java.math.BigDecimal value) {
        return value == null ? "" : String.format("%.2f %%", value);
    }
}
