package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Totals of a group of sales (RF07, FR-07.4): number of sales, subtotal, VAT, total and
 * average ticket. The voided sales are only counted apart; they are never added to a total.
 * It is used by the sales history and by the reports by salesperson and by customer.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class SalesSummary {

    private int salesCount;
    private int voidedCount;
    private BigDecimal subtotal = Money.ZERO;
    private BigDecimal vatAmount = Money.ZERO;
    private BigDecimal total = Money.ZERO;
    private LocalDateTime lastSaleDateTime;

    public SalesSummary(List<Sale> sales) {
        for (Sale sale : new ArrayList<>(sales)) {
            add(sale);
        }
    }

    private void add(Sale sale) {
        if (sale.isVoided()) {
            voidedCount++;
            return;
        }
        salesCount++;
        subtotal = subtotal.add(sale.getSubtotal());
        vatAmount = vatAmount.add(sale.getVatAmount());
        total = total.add(sale.getTotal());
        if (lastSaleDateTime == null || sale.getDateTime().isAfter(lastSaleDateTime)) {
            lastSaleDateTime = sale.getDateTime();
        }
    }

    /**
     * Average ticket: total / number of sales, rounded HALF_UP to 2 decimals (0.00 without sales).
     */
    public BigDecimal getAverageTicket() {
        if (salesCount == 0) {
            return Money.ZERO;
        }
        return total.divide(BigDecimal.valueOf(salesCount), Money.SCALE, Money.ROUNDING);
    }

    @Override
    public String toString() {
        return "SalesSummary{" + "salesCount=" + salesCount + ", voidedCount=" + voidedCount + ", subtotal="
                + subtotal + ", vatAmount=" + vatAmount + ", total=" + total + ", averageTicket="
                + getAverageTicket() + '}';
    }

    public int getSalesCount() {
        return salesCount;
    }

    public int getVoidedCount() {
        return voidedCount;
    }

    public BigDecimal getSubtotal() {
        return Money.round(subtotal);
    }

    public BigDecimal getVatAmount() {
        return Money.round(vatAmount);
    }

    public BigDecimal getTotal() {
        return Money.round(total);
    }

    /**
     * @return the date of the last sale that was not voided, or null if there is none
     */
    public LocalDateTime getLastSaleDateTime() {
        return lastSaleDateTime;
    }
}
