package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.CsvWriter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Sales by salesperson of a period (RF01, OI-08): for each user, the number of sales,
 * the total sold, the average ticket and the number of voided sales.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class SalesBySalespersonReport implements Report {

    private final Period period;
    private LocalDateTime generatedAt;
    private List<Sale> sales;

    public SalesBySalespersonReport(Period period, List<Sale> sales) {
        this.period = period;
        this.sales = new ArrayList<>(sales);
    }

    /**
     * Keeps only the sales of the period (voided ones too, to count them) and saves the date.
     */
    @Override
    public void generate() {
        List<Sale> salesOfPeriod = new ArrayList<>();
        for (Sale sale : sales) {
            if (period.contains(sale.getDateTime())) {
                salesOfPeriod.add(sale);
            }
        }
        sales = salesOfPeriod;
        generatedAt = LocalDateTime.now();
    }

    /**
     * @return the users with sales in the period, the one that sold more first
     */
    public List<User> getSalespeople() {
        List<User> salespeople = new ArrayList<>();
        for (Sale sale : sales) {
            if (!salespeople.contains(sale.getRegisteredBy())) {
                salespeople.add(sale.getRegisteredBy());
            }
        }
        salespeople.sort((a, b) -> getSummary(b).getTotal().compareTo(getSummary(a).getTotal()));
        return salespeople;
    }

    public SalesSummary getSummary(User salesperson) {
        List<Sale> salesOfUser = new ArrayList<>();
        for (Sale sale : sales) {
            if (sale.getRegisteredBy() == salesperson) {
                salesOfUser.add(sale);
            }
        }
        return new SalesSummary(salesOfUser);
    }

    /**
     * @return the totals of all the salespeople together
     */
    public SalesSummary getTotalSummary() {
        return new SalesSummary(sales);
    }

    @Override
    public String toString() {
        return "SalesBySalespersonReport{" + "period=" + period + ", generatedAt=" + generatedAt + ", sales="
                + sales.size() + '}';
    }

    @Override
    public Period getPeriod() {
        return period;
    }

    @Override
    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public List<Sale> getSales() {
        return sales;
    }

    @Override
    public String getTitle() {
        return "REPORTE DE VENTAS POR VENDEDOR";
    }

    @Override
    public String getFileName() {
        return "reporte_vendedores";
    }

    @Override
    public List<String[]> toRows() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Usuario", "Nombre", "Ventas", "Total vendido", "Ticket promedio", "Ventas anuladas"});
        for (User user : getSalespeople()) {
            SalesSummary summary = getSummary(user);
            rows.add(new String[]{user.getUsername(), user.getFullName(), String.valueOf(summary.getSalesCount()),
                CsvWriter.money(summary.getTotal()), CsvWriter.money(summary.getAverageTicket()),
                String.valueOf(summary.getVoidedCount())});
        }
        SalesSummary total = getTotalSummary();
        rows.add(new String[0]);
        rows.add(new String[]{"Total", "", String.valueOf(total.getSalesCount()), CsvWriter.money(total.getTotal()),
            CsvWriter.money(total.getAverageTicket()), String.valueOf(total.getVoidedCount())});
        return rows;
    }
}
