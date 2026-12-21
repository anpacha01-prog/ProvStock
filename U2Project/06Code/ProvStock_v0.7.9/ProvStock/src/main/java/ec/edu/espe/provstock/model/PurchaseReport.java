package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Purchases report by supplier of a period (FR-09.3). (RF09)
 * It only calculates the data; the view and the CSV exporter give it its format (CC-15, D2).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class PurchaseReport {

    private final Period period;
    private LocalDateTime generatedAt;
    private List<Purchase> purchases;

    public PurchaseReport(Period period, List<Purchase> purchases) {
        this.period = period;
        this.purchases = new ArrayList<>(purchases);
    }

    /**
     * Keeps only the purchases of the period and saves the date of generation.
     */
    public void generate() {
        List<Purchase> purchasesOfPeriod = new ArrayList<>();
        for (Purchase purchase : purchases) {
            if (period.contains(purchase.getDateTime())) {
                purchasesOfPeriod.add(purchase);
            }
        }
        purchases = purchasesOfPeriod;
        generatedAt = LocalDateTime.now();
    }

    public BigDecimal getTotalCost() {
        BigDecimal total = BigDecimal.ZERO;
        for (Purchase purchase : purchases) {
            total = total.add(purchase.getTotal());
        }
        return Money.round(total);
    }

    public BigDecimal getTotalBySupplier(Supplier supplier) {
        BigDecimal total = BigDecimal.ZERO;
        for (Purchase purchase : getPurchasesOf(supplier)) {
            total = total.add(purchase.getTotal());
        }
        return Money.round(total);
    }

    /**
     * @return the suppliers of the purchases of the period, in order of appearance
     */
    public List<Supplier> getSuppliers() {
        List<Supplier> suppliers = new ArrayList<>();
        for (Purchase purchase : purchases) {
            if (!suppliers.contains(purchase.getSupplier())) {
                suppliers.add(purchase.getSupplier());
            }
        }
        return suppliers;
    }

    public List<Purchase> getPurchasesOf(Supplier supplier) {
        List<Purchase> result = new ArrayList<>();
        for (Purchase purchase : purchases) {
            if (purchase.getSupplier() == supplier) {
                result.add(purchase);
            }
        }
        return result;
    }

    @Override
    public String toString() {
        return "PurchaseReport{" + "period=" + period + ", generatedAt=" + generatedAt + ", purchases="
                + purchases.size() + ", totalCost=" + getTotalCost() + '}';
    }

    public Period getPeriod() {
        return period;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public List<Purchase> getPurchases() {
        return purchases;
    }
}
