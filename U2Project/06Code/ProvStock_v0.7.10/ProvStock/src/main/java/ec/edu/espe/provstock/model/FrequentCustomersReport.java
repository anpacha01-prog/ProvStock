package ec.edu.espe.provstock.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Frequent customers of a period (RF02, OI-08): for each customer, the total bought, the
 * number of purchases, the average ticket and the date of the last purchase, from the
 * biggest total to the smallest. Voided sales are not counted. The "Consumidor Final"
 * is not a real customer, so it is left out of the ranking.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrequentCustomersReport {

    private final Period period;
    private LocalDateTime generatedAt;
    private List<Sale> sales;

    public FrequentCustomersReport(Period period, List<Sale> sales) {
        this.period = period;
        this.sales = new ArrayList<>(sales);
    }

    /**
     * Keeps the sales of the period that were not voided and are not for the Consumidor Final.
     */
    public void generate() {
        List<Sale> salesOfPeriod = new ArrayList<>();
        for (Sale sale : sales) {
            if (!sale.isVoided() && !sale.getCustomer().isFinalConsumer() && period.contains(sale.getDateTime())) {
                salesOfPeriod.add(sale);
            }
        }
        sales = salesOfPeriod;
        generatedAt = LocalDateTime.now();
    }

    /**
     * @return the customers of the period, the one that bought more first
     */
    public List<Customer> getCustomers() {
        List<Customer> customers = new ArrayList<>();
        for (Sale sale : sales) {
            if (!customers.contains(sale.getCustomer())) {
                customers.add(sale.getCustomer());
            }
        }
        customers.sort((a, b) -> getSummary(b).getTotal().compareTo(getSummary(a).getTotal()));
        return customers;
    }

    public SalesSummary getSummary(Customer customer) {
        List<Sale> salesOfCustomer = new ArrayList<>();
        for (Sale sale : sales) {
            if (sale.getCustomer() == customer) {
                salesOfCustomer.add(sale);
            }
        }
        return new SalesSummary(salesOfCustomer);
    }

    public SalesSummary getTotalSummary() {
        return new SalesSummary(sales);
    }

    @Override
    public String toString() {
        return "FrequentCustomersReport{" + "period=" + period + ", generatedAt=" + generatedAt + ", sales="
                + sales.size() + '}';
    }

    public Period getPeriod() {
        return period;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public List<Sale> getSales() {
        return sales;
    }
}
