package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.CsvWriter;
import ec.edu.espe.provstock.utils.Formats;
import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sales report of a period (FR-09.1). (RF09)
 * It only calculates the data; the view and the CSV exporter give it its format (CC-15, D2).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class SalesReport implements Report {

    private final Period period;
    private LocalDateTime generatedAt;
    private List<Sale> sales;

    public SalesReport(Period period, List<Sale> sales) {
        this.period = period;
        this.sales = new ArrayList<>(sales);
    }

    /**
     * Keeps only the sales of the period and saves the date of generation.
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
     * Voided sales are not counted.
     */
    public int getSalesCount() {
        int count = 0;
        for (Sale sale : sales) {
            if (!sale.isVoided()) {
                count++;
            }
        }
        return count;
    }

    public BigDecimal getTotalSold() {
        BigDecimal total = BigDecimal.ZERO;
        for (Sale sale : sales) {
            if (!sale.isVoided()) {
                total = total.add(sale.getTotal());
            }
        }
        return Money.round(total);
    }

    public BigDecimal getVatCollected() {
        BigDecimal vat = BigDecimal.ZERO;
        for (Sale sale : sales) {
            if (!sale.isVoided()) {
                vat = vat.add(sale.getVatAmount());
            }
        }
        return Money.round(vat);
    }

    /**
     * @return the users that registered sales in the period, in order of appearance
     */
    public List<User> getSalespeople() {
        List<User> salespeople = new ArrayList<>();
        for (Sale sale : sales) {
            if (!salespeople.contains(sale.getRegisteredBy())) {
                salespeople.add(sale.getRegisteredBy());
            }
        }
        return salespeople;
    }

    public BigDecimal getTotalBySalesperson(User user) {
        BigDecimal total = BigDecimal.ZERO;
        for (Sale sale : sales) {
            if (!sale.isVoided() && sale.getRegisteredBy() == user) {
                total = total.add(sale.getTotal());
            }
        }
        return Money.round(total);
    }

    public List<Product> getBestSellingProducts(int limit) {
        Map<Product, Double> quantities = getQuantitiesSold();
        List<Product> products = new ArrayList<>(quantities.keySet());
        products.sort((a, b) -> Double.compare(quantities.get(b), quantities.get(a)));
        if (products.size() > limit) {
            products = new ArrayList<>(products.subList(0, limit));
        }
        return products;
    }

    /**
     * @return the quantity of the product sold in the period (voided sales are not counted)
     */
    public double getQuantitySold(Product product) {
        return getQuantitiesSold().getOrDefault(product, 0.0);
    }

    private Map<Product, Double> getQuantitiesSold() {
        Map<Product, Double> quantities = new LinkedHashMap<>();
        for (Sale sale : sales) {
            if (sale.isVoided()) {
                continue;
            }
            for (SaleDetail detail : sale.getDetails()) {
                quantities.merge(detail.getProduct(), detail.getQuantity(), Double::sum);
            }
        }
        return quantities;
    }

    @Override
    public String toString() {
        return "SalesReport{" + "period=" + period + ", generatedAt=" + generatedAt + ", sales=" + sales.size()
                + ", totalSold=" + getTotalSold() + '}';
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
        return "REPORTE DE VENTAS";
    }

    @Override
    public String getFileName() {
        return "reporte_ventas";
    }

    @Override
    public List<String[]> toRows() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Numero", "Fecha", "Cliente", "Identificacion", "Vendedor", "Forma de pago",
            "Subtotal", "IVA", "Total", "Estado"});
        for (Sale sale : getSales()) {
            rows.add(new String[]{String.valueOf(sale.getNumber()), Formats.dateTime(sale.getDateTime()),
                sale.getCustomer().getName(), sale.getCustomer().getIdentificationNumber(),
                sale.getRegisteredBy().getUsername(), sale.getPaymentMethod().getLabel(),
                CsvWriter.money(sale.getSubtotal()), CsvWriter.money(sale.getVatAmount()),
                CsvWriter.money(sale.getTotal()), sale.getStatus().getLabel()});
        }
        rows.add(new String[0]);
        rows.add(new String[]{"Ventas registradas (sin anuladas)", String.valueOf(getSalesCount())});
        rows.add(new String[]{"Total vendido", CsvWriter.money(getTotalSold())});
        rows.add(new String[]{"IVA recaudado", CsvWriter.money(getVatCollected())});
        return rows;
    }
}
