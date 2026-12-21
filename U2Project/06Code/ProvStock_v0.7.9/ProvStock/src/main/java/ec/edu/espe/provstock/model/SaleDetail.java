package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;

/**
 * One line of a sale. It can not exist without its sale (composition). It keeps the price and the
 * purchase cost that the product had on the day of the sale, so the profit of an old sale does
 * not change when the product changes. (RF04)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class SaleDetail {

    private int id;
    private Product product;
    private double quantity;
    private BigDecimal unitPrice;
    private BigDecimal unitCost;

    /**
     * A new line, with the current purchase cost of the product.
     */
    public SaleDetail(Product product, double quantity, BigDecimal unitPrice) {
        this(product, quantity, unitPrice, product == null ? Money.ZERO : product.getPurchaseCost());
    }

    public SaleDetail(Product product, double quantity, BigDecimal unitPrice, BigDecimal unitCost) {
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.unitCost = unitCost;
    }

    /**
     * quantity x unit price, rounded to 2 decimals (BR-06).
     */
    public BigDecimal calculateSubtotal() {
        return Money.times(quantity, unitPrice);
    }

    /**
     * Cost of what was sold: quantity x unit cost, rounded to 2 decimals.
     */
    public BigDecimal calculateCost() {
        return Money.times(quantity, unitCost);
    }

    public boolean validate() {
        return product != null && quantity > 0 && unitPrice != null && !Money.isNegative(unitPrice);
    }

    @Override
    public String toString() {
        return "SaleDetail{" + "product=" + (product == null ? null : product.getCode()) + ", quantity=" + quantity
                + ", unitPrice=" + unitPrice + ", subtotal=" + calculateSubtotal() + '}';
    }

    /**
     * @return the key of the line in the database (0 until the sale is registered)
     */
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Product getProduct() {
        return product;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    /**
     * SalesManager uses it when the sale is registered: a purchase could have changed the cost
     * while the sale was open.
     */
    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }
}
