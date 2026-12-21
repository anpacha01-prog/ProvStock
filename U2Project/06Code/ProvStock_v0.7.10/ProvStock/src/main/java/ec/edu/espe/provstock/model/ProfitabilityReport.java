package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Profitability by product of a period (RF03, OI-08). For each product sold:
 * units sold x (sale price - purchase cost). The price and the cost are the ones saved in each
 * sale line, so the profit of a past sale does not change when the product changes.
 * Voided sales are not counted. The products with the biggest profit go first.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProfitabilityReport {

    private final Period period;
    private LocalDateTime generatedAt;
    private List<Sale> sales;

    public ProfitabilityReport(Period period, List<Sale> sales) {
        this.period = period;
        this.sales = new ArrayList<>(sales);
    }

    /**
     * Keeps the sales of the period that were not voided and saves the date of generation.
     */
    public void generate() {
        List<Sale> salesOfPeriod = new ArrayList<>();
        for (Sale sale : sales) {
            if (!sale.isVoided() && period.contains(sale.getDateTime())) {
                salesOfPeriod.add(sale);
            }
        }
        sales = salesOfPeriod;
        generatedAt = LocalDateTime.now();
    }

    /**
     * @return the products sold in the period, the one with the biggest profit first
     */
    public List<Product> getProducts() {
        List<Product> products = new ArrayList<>();
        for (SaleDetail detail : getDetails()) {
            if (!products.contains(detail.getProduct())) {
                products.add(detail.getProduct());
            }
        }
        products.sort((a, b) -> getProfit(b).compareTo(getProfit(a)));
        return products;
    }

    public double getQuantitySold(Product product) {
        double quantity = 0;
        for (SaleDetail detail : getDetailsOf(product)) {
            quantity = quantity + detail.getQuantity();
        }
        return Math.round(quantity * 1000.0) / 1000.0;
    }

    /**
     * Money received for the product, without VAT: sum of quantity x sale price.
     */
    public BigDecimal getRevenue(Product product) {
        BigDecimal revenue = BigDecimal.ZERO;
        for (SaleDetail detail : getDetailsOf(product)) {
            revenue = revenue.add(detail.calculateSubtotal());
        }
        return Money.round(revenue);
    }

    /**
     * Cost of what was sold: sum of quantity x cost of each sale line.
     */
    public BigDecimal getCost(Product product) {
        BigDecimal cost = BigDecimal.ZERO;
        for (SaleDetail detail : getDetailsOf(product)) {
            cost = cost.add(detail.calculateCost());
        }
        return Money.round(cost);
    }

    /**
     * Units sold x (price - cost) = revenue - cost.
     */
    public BigDecimal getProfit(Product product) {
        return Money.round(getRevenue(product).subtract(getCost(product)));
    }

    /**
     * Profit / revenue x 100, with 2 decimals.
     */
    public BigDecimal getMargin(Product product) {
        return margin(getProfit(product), getRevenue(product));
    }

    public BigDecimal getTotalRevenue() {
        BigDecimal total = BigDecimal.ZERO;
        for (Product product : getProducts()) {
            total = total.add(getRevenue(product));
        }
        return Money.round(total);
    }

    public BigDecimal getTotalProfit() {
        BigDecimal total = BigDecimal.ZERO;
        for (Product product : getProducts()) {
            total = total.add(getProfit(product));
        }
        return Money.round(total);
    }

    public BigDecimal getTotalMargin() {
        return margin(getTotalProfit(), getTotalRevenue());
    }

    private static BigDecimal margin(BigDecimal profit, BigDecimal revenue) {
        if (revenue.signum() == 0) {
            return Money.ZERO;
        }
        return profit.multiply(BigDecimal.valueOf(100)).divide(revenue, Money.SCALE, Money.ROUNDING);
    }

    private List<SaleDetail> getDetails() {
        List<SaleDetail> details = new ArrayList<>();
        for (Sale sale : sales) {
            details.addAll(sale.getDetails());
        }
        return details;
    }

    private List<SaleDetail> getDetailsOf(Product product) {
        List<SaleDetail> details = new ArrayList<>();
        for (SaleDetail detail : getDetails()) {
            if (detail.getProduct() == product) {
                details.add(detail);
            }
        }
        return details;
    }

    @Override
    public String toString() {
        return "ProfitabilityReport{" + "period=" + period + ", generatedAt=" + generatedAt + ", totalProfit="
                + getTotalProfit() + '}';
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
