package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Products without sales in a period (FR-09.5). (RF09)
 * It only calculates the data; the view and the CSV exporter give it its format (CC-15, D2).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class SlowMovingProductsReport {

    private final Period period;
    private LocalDateTime generatedAt;
    private List<Product> products;
    private List<Sale> sales;

    public SlowMovingProductsReport(Period period, List<Product> products, List<Sale> sales) {
        this.period = period;
        this.products = new ArrayList<>(products);
        this.sales = new ArrayList<>(sales);
    }

    /**
     * Keeps the active products and the sales of the period that were not voided.
     */
    public void generate() {
        List<Product> activeProducts = new ArrayList<>();
        for (Product product : products) {
            if (product.isActive()) {
                activeProducts.add(product);
            }
        }
        List<Sale> salesOfPeriod = new ArrayList<>();
        for (Sale sale : sales) {
            if (!sale.isVoided() && period.contains(sale.getDateTime())) {
                salesOfPeriod.add(sale);
            }
        }
        products = activeProducts;
        sales = salesOfPeriod;
        generatedAt = LocalDateTime.now();
    }

    public List<Product> getProductsWithoutSales() {
        List<Product> productsWithoutSales = new ArrayList<>();
        for (Product product : products) {
            if (!wasSold(product)) {
                productsWithoutSales.add(product);
            }
        }
        return productsWithoutSales;
    }

    private boolean wasSold(Product product) {
        for (Sale sale : sales) {
            for (SaleDetail detail : sale.getDetails()) {
                if (detail.getProduct() == product) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Value of the stock that did not move (money stopped in the warehouse).
     */
    public BigDecimal getImmobilizedValue() {
        BigDecimal total = BigDecimal.ZERO;
        for (Product product : getProductsWithoutSales()) {
            total = total.add(product.getStockValue());
        }
        return Money.round(total);
    }

    @Override
    public String toString() {
        return "SlowMovingProductsReport{" + "period=" + period + ", generatedAt=" + generatedAt
                + ", productsWithoutSales=" + getProductsWithoutSales().size() + '}';
    }

    public Period getPeriod() {
        return period;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public List<Product> getProducts() {
        return products;
    }

    public List<Sale> getSales() {
        return sales;
    }
}
