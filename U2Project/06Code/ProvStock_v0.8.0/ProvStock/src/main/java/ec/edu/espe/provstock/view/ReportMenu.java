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
import java.time.LocalDateTime;
import java.util.List;

/**
 * UC-19 Generate reports, which includes UC-20 Export report to CSV. (RF09)
 * Seven reports: the four of RF09 and the three new ones of OI-08 (RF01, RF02, RF03).
 * The reports only give data; this class builds the text shown in the console (CC-15, D2).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ReportMenu {

    private final InputReader input;
    private final ReportGenerator reportGenerator;
    private final ConsoleHelper console;
    private final CsvReportExporter exporter = new CsvReportExporter();

    public ReportMenu(AppContext context, ConsoleHelper console) {
        this(context, console, context.getInput());
    }

    /**
     * Used by the graphical interface (FrmReports): the dates are read from the given InputReader.
     */
    public ReportMenu(AppContext context, ConsoleHelper console, InputReader input) {
        this.input = input;
        this.reportGenerator = context.getReportGenerator();
        this.console = console;
    }

    public void generateReports() {
        while (true) {
            int option = console.showMenu("Generar reportes", "Volver", "Reporte de ventas",
                    "Reporte de inventario", "Reporte de compras por proveedor", "Reporte de productos sin movimiento",
                    "Reporte de ventas por vendedor", "Reporte de clientes frecuentes",
                    "Reporte de rentabilidad por producto");
            if (option == 0) {
                return;
            }
            generateReport(option);
        }
    }

    /**
     * Generates one report: 1 sales, 2 inventory, 3 purchases, 4 slow moving products,
     * 5 sales by salesperson, 6 frequent customers, 7 profitability.
     */
    public void generateReport(int option) {
        switch (option) {
            case 1 -> console.runSafely(this::salesReport);
            case 2 -> console.runSafely(this::inventoryReport);
            case 3 -> console.runSafely(this::purchaseReport);
            case 4 -> console.runSafely(this::slowMovingReport);
            case 5 -> console.runSafely(this::salespersonReport);
            case 6 -> console.runSafely(this::frequentCustomersReport);
            case 7 -> console.runSafely(this::profitabilityReport);
            default -> console.showInvalidOption();
        }
    }

    // =====================================================================
    // Sales report (FR-09.1)
    // =====================================================================
    private void salesReport() {
        SalesReport report = reportGenerator.generateSalesReport(input.readDate("Desde"), input.readDate("Hasta"));
        printTitle("REPORTE DE VENTAS", report.getPeriod(), report.getGeneratedAt());
        printLine(86);
        System.out.printf("%-6s %-17s %-22s %-14s %-12s %10s%n", "Num", "Fecha", "Cliente", "Vendedor", "Estado",
                "Total");
        for (Sale sale : report.getSales()) {
            System.out.printf("%-6d %-17s %-22s %-14s %-12s %10.2f%n", sale.getNumber(),
                    Formats.dateTime(sale.getDateTime()), Formats.cut(sale.getCustomer().getName(), 22),
                    Formats.cut(sale.getRegisteredBy().getUsername(), 14), sale.getStatus().getLabel(),
                    sale.getTotal());
        }
        printLine(86);
        System.out.printf("Ventas registradas: %d%n", report.getSalesCount());
        System.out.printf("Total vendido:      $%.2f%n", report.getTotalSold());
        System.out.printf("IVA recaudado:      $%.2f%n", report.getVatCollected());
        System.out.println("\nTotal por vendedor:");
        for (User user : report.getSalespeople()) {
            System.out.printf("  %-30s $%.2f%n", user.getFullName(), report.getTotalBySalesperson(user));
        }
        System.out.println("\nProductos más vendidos:");
        int position = 1;
        for (Product product : report.getBestSellingProducts(5)) {
            System.out.printf("  %d. %-12s %-35s %.2f %s%n", position, product.getCode(),
                    Formats.cut(product.getName(), 35), report.getQuantitySold(product),
                    product.getUnitOfMeasure().getSymbol());
            position++;
        }
        printSaved(exporter.export(report));
    }

    // =====================================================================
    // Inventory report (FR-09.2)
    // =====================================================================
    private void inventoryReport() {
        InventoryReport report = reportGenerator.generateInventoryReport();
        printTitle("REPORTE DE INVENTARIO", null, report.getGeneratedAt());
        printLine(88);
        System.out.printf("%-10s %-28s %-6s %10s %10s %9s %10s%n", "Código", "Producto", "Unidad", "Stock", "Mínimo",
                "Costo", "Valor");
        for (Product product : report.getProducts()) {
            System.out.printf("%-10s %-28s %-6s %10.2f %10.2f %9.2f %10.2f%s%n", product.getCode(),
                    Formats.cut(product.getName(), 28), product.getUnitOfMeasure().getSymbol(),
                    product.getCurrentStock(), product.getMinimumStock(), product.getPurchaseCost(),
                    product.getStockValue(), product.isLowStock() ? " *" : "");
        }
        printLine(88);
        System.out.printf("Productos: %d (con stock bajo: %d)%n", report.getProducts().size(),
                report.getLowStockCount());
        System.out.printf("Valor total del stock: $%.2f%n", report.getTotalStockValue());
        System.out.println("(*) Stock igual o menor al mínimo");
        printSaved(exporter.export(report));
    }

    // =====================================================================
    // Purchases report by supplier (FR-09.3)
    // =====================================================================
    private void purchaseReport() {
        PurchaseReport report = reportGenerator.generatePurchaseReport(input.readDate("Desde"),
                input.readDate("Hasta"));
        printTitle("REPORTE DE COMPRAS POR PROVEEDOR", report.getPeriod(), report.getGeneratedAt());
        for (Supplier supplier : report.getSuppliers()) {
            printLine(80);
            System.out.println(supplier.getName() + " (RUC " + supplier.getRuc() + ")");
            for (Purchase purchase : report.getPurchasesOf(supplier)) {
                String invoice = purchase.getSupplierInvoiceNumber();
                System.out.printf("  Compra %-5d %-17s Factura %-20s $%10.2f%n", purchase.getNumber(),
                        Formats.dateTime(purchase.getDateTime()), invoice.isEmpty() ? "-" : invoice,
                        purchase.getTotal());
            }
            System.out.printf("  Total del proveedor: $%.2f%n", report.getTotalBySupplier(supplier));
        }
        printLine(80);
        System.out.printf("Compras: %d%n", report.getPurchases().size());
        System.out.printf("Costo total: $%.2f%n", report.getTotalCost());
        printSaved(exporter.export(report));
    }

    // =====================================================================
    // Slow-moving products report (FR-09.5)
    // =====================================================================
    private void slowMovingReport() {
        SlowMovingProductsReport report = reportGenerator.generateSlowMovingReport(input.readDate("Desde"),
                input.readDate("Hasta"));
        printTitle("REPORTE DE PRODUCTOS SIN MOVIMIENTO", report.getPeriod(), report.getGeneratedAt());
        printLine(76);
        System.out.printf("%-10s %-32s %-6s %10s %12s%n", "Código", "Producto", "Unidad", "Stock", "Valor");
        List<Product> productsWithoutSales = report.getProductsWithoutSales();
        for (Product product : productsWithoutSales) {
            System.out.printf("%-10s %-32s %-6s %10.2f %12.2f%n", product.getCode(), Formats.cut(product.getName(), 32),
                    product.getUnitOfMeasure().getSymbol(), product.getCurrentStock(), product.getStockValue());
        }
        printLine(76);
        System.out.printf("Productos sin ventas: %d%n", productsWithoutSales.size());
        System.out.printf("Valor inmovilizado: $%.2f%n", report.getImmobilizedValue());
        printSaved(exporter.export(report));
    }

    // =====================================================================
    // Sales by salesperson (RF01, OI-08)
    // =====================================================================
    private void salespersonReport() {
        SalesBySalespersonReport report = reportGenerator.generateSalespersonReport(input.readDate("Desde"),
                input.readDate("Hasta"));
        printTitle("REPORTE DE VENTAS POR VENDEDOR", report.getPeriod(), report.getGeneratedAt());
        printLine(86);
        System.out.printf("%-14s %-28s %7s %12s %12s %9s%n", "Usuario", "Nombre", "Ventas", "Total", "Ticket prom.",
                "Anuladas");
        for (User user : report.getSalespeople()) {
            printSummaryRow(user.getUsername(), user.getFullName(), report.getSummary(user));
        }
        printLine(86);
        printSummaryRow("TOTAL", "", report.getTotalSummary());
        printSaved(exporter.export(report));
    }

    private void printSummaryRow(String username, String name, SalesSummary summary) {
        System.out.printf("%-14s %-28s %7d %12.2f %12.2f %9d%n", Formats.cut(username, 14), Formats.cut(name, 28),
                summary.getSalesCount(), summary.getTotal(), summary.getAverageTicket(), summary.getVoidedCount());
    }

    // =====================================================================
    // Frequent customers (RF02, OI-08)
    // =====================================================================
    private void frequentCustomersReport() {
        FrequentCustomersReport report = reportGenerator.generateFrequentCustomersReport(input.readDate("Desde"),
                input.readDate("Hasta"));
        printTitle("REPORTE DE CLIENTES FRECUENTES", report.getPeriod(), report.getGeneratedAt());
        printLine(92);
        System.out.printf("%-3s %-26s %8s %12s %12s  %-17s%n", "#", "Cliente", "Compras", "Total", "Ticket prom.",
                "Última compra");
        int position = 1;
        for (Customer customer : report.getCustomers()) {
            SalesSummary summary = report.getSummary(customer);
            System.out.printf("%-3d %-26s %8d %12.2f %12.2f  %-17s%n", position, Formats.cut(customer.getName(), 26),
                    summary.getSalesCount(), summary.getTotal(), summary.getAverageTicket(),
                    Formats.dateTime(summary.getLastSaleDateTime()));
            position++;
        }
        printLine(92);
        System.out.printf("Clientes: %d   Total vendido a clientes registrados: $%.2f%n", report.getCustomers().size(),
                report.getTotalSummary().getTotal());
        System.out.println("(No incluye las ventas a Consumidor Final ni las ventas anuladas)");
        printSaved(exporter.export(report));
    }

    // =====================================================================
    // Profitability by product (RF03, OI-08)
    // =====================================================================
    private void profitabilityReport() {
        ProfitabilityReport report = reportGenerator.generateProfitabilityReport(input.readDate("Desde"),
                input.readDate("Hasta"));
        printTitle("REPORTE DE RENTABILIDAD POR PRODUCTO", report.getPeriod(), report.getGeneratedAt());
        printLine(92);
        System.out.printf("%-10s %-24s %10s %-5s %11s %11s %11s %8s%n", "Código", "Producto", "Cantidad", "Unid.",
                "Ingreso", "Costo", "Ganancia", "Margen");
        for (Product product : report.getProducts()) {
            System.out.printf("%-10s %-24s %10.2f %-5s %11.2f %11.2f %11.2f %7.2f%%%n", product.getCode(),
                    Formats.cut(product.getName(), 24), report.getQuantitySold(product),
                    product.getUnitOfMeasure().getSymbol(), report.getRevenue(product), report.getCost(product),
                    report.getProfit(product), report.getMargin(product));
        }
        printLine(92);
        System.out.printf("Ingreso sin IVA: $%.2f   Ganancia: $%.2f   Margen: %.2f%%%n", report.getTotalRevenue(),
                report.getTotalProfit(), report.getTotalMargin());
        System.out.println("(Ganancia = unidades vendidas x (precio - costo de compra actual))");
        printSaved(exporter.export(report));
    }

    // =====================================================================
    // Common parts of the reports
    // =====================================================================
    private void printTitle(String title, Period period, LocalDateTime generatedAt) {
        System.out.println();
        System.out.println(title);
        if (period != null) {
            System.out.println("Periodo: " + Formats.date(period.getStartDate()) + " a "
                    + Formats.date(period.getEndDate()));
        }
        System.out.println("Generado: " + Formats.dateTime(generatedAt));
    }

    private void printLine(int length) {
        System.out.println("-".repeat(length));
    }

    /**
     * UC-20: the report is also saved as a CSV file in the "reports" folder.
     */
    private void printSaved(String path) {
        System.out.println("Reporte CSV guardado en: " + path);
    }
}
