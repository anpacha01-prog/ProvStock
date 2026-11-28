package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.FrequentCustomersReport;
import ec.edu.espe.provstock.model.InventoryReport;
import ec.edu.espe.provstock.model.Period;
import ec.edu.espe.provstock.model.ProfitabilityReport;
import ec.edu.espe.provstock.model.PurchaseReport;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.SaleFilter;
import ec.edu.espe.provstock.model.SalesBySalespersonReport;
import ec.edu.espe.provstock.model.SalesReport;
import ec.edu.espe.provstock.model.SlowMovingProductsReport;
import ec.edu.espe.provstock.persistence.FileManager;
import java.time.LocalDate;

/**
 * Creates the seven reports (UC-19, UC-20, OI-08). (RF09, RF01, RF02, RF03)
 * The reports only return data; the view shows them and CsvReportExporter writes the CSV (CC-15, D2).
 * Before every report the data is read again from the JSON database (FileManager).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ReportGenerator {

    //directed associations to other control classes (note N8 of the UML Design Specification)
    private final SalesManager salesManager;
    private final PurchasingManager purchasingManager;
    private final ProductCatalog productCatalog;
    private final FileManager fileManager;
    private final AccessManager accessManager;

    public ReportGenerator(SalesManager salesManager, PurchasingManager purchasingManager,
            ProductCatalog productCatalog, FileManager fileManager, AccessManager accessManager) {
        this.salesManager = salesManager;
        this.purchasingManager = purchasingManager;
        this.productCatalog = productCatalog;
        this.fileManager = fileManager;
        this.accessManager = accessManager;
    }

    public SalesReport generateSalesReport(LocalDate start, LocalDate end) {
        Period period = startReport(start, end);
        SalesReport report = new SalesReport(period, salesManager.filterSales(new SaleFilter().from(start).to(end)));
        report.generate();
        return report;
    }

    public InventoryReport generateInventoryReport() {
        accessManager.requirePermission(Role.GENERATE_REPORTS);
        readDatabase();
        InventoryReport report = new InventoryReport(productCatalog.getActiveProducts());
        report.generate();
        return report;
    }

    public PurchaseReport generatePurchaseReport(LocalDate start, LocalDate end) {
        Period period = startReport(start, end);
        PurchaseReport report = new PurchaseReport(period, purchasingManager.getPurchases(start, end));
        report.generate();
        return report;
    }

    public SlowMovingProductsReport generateSlowMovingReport(LocalDate start, LocalDate end) {
        Period period = startReport(start, end);
        SlowMovingProductsReport report = new SlowMovingProductsReport(period, productCatalog.getActiveProducts(),
                salesManager.filterSales(new SaleFilter().from(start).to(end)));
        report.generate();
        return report;
    }

    /**
     * RF01: number of sales, total, average ticket and voided sales of each salesperson.
     */
    public SalesBySalespersonReport generateSalespersonReport(LocalDate start, LocalDate end) {
        Period period = startReport(start, end);
        SalesBySalespersonReport report = new SalesBySalespersonReport(period,
                salesManager.filterSales(new SaleFilter().from(start).to(end)));
        report.generate();
        return report;
    }

    /**
     * RF02: customers ordered by the total they bought in the period.
     */
    public FrequentCustomersReport generateFrequentCustomersReport(LocalDate start, LocalDate end) {
        Period period = startReport(start, end);
        FrequentCustomersReport report = new FrequentCustomersReport(period,
                salesManager.filterSales(new SaleFilter().from(start).to(end)));
        report.generate();
        return report;
    }

    /**
     * RF03: profit of each product sold in the period.
     */
    public ProfitabilityReport generateProfitabilityReport(LocalDate start, LocalDate end) {
        Period period = startReport(start, end);
        ProfitabilityReport report = new ProfitabilityReport(period,
                salesManager.filterSales(new SaleFilter().from(start).to(end)));
        report.generate();
        return report;
    }

    /**
     * D6: only the owner generates reports. The Period checks the dates (CC-03).
     */
    private Period startReport(LocalDate start, LocalDate end) {
        accessManager.requirePermission(Role.GENERATE_REPORTS);
        Period period = new Period(start, end);
        readDatabase();
        return period;
    }

    /**
     * Reads the JSON files again, so the report uses the data saved in the database.
     */
    private void readDatabase() {
        if (fileManager != null && fileManager.hasSavedData()) {
            fileManager.loadAll();
        }
    }
}
