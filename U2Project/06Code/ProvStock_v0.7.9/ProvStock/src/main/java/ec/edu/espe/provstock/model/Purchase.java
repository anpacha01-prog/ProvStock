package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Merchandise bought from a supplier (Table B5). (RF06)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class Purchase {

    private int number;
    private LocalDateTime dateTime;
    private User registeredBy;
    private Supplier supplier;
    private String supplierInvoiceNumber;
    private List<PurchaseDetail> details;
    private BigDecimal total;

    /**
     * A new purchase has number 0. PurchasingManager gives it its number when it is registered.
     * The supplier invoice number is optional (UC-15): null is saved as an empty text.
     */
    public Purchase(Supplier supplier, User registeredBy, String supplierInvoiceNumber) {
        this.number = 0;
        this.supplier = supplier;
        this.registeredBy = registeredBy;
        this.supplierInvoiceNumber = supplierInvoiceNumber == null ? "" : supplierInvoiceNumber.trim();
        this.details = new ArrayList<>();
        this.total = Money.ZERO;
    }

    /**
     * Rejects inactive products (FR-03.5). If the product is already in the purchase with the same
     * unit cost, the quantities are added; with another cost it goes in its own line, so every
     * unit keeps the cost that was paid (1 at $1 and 2 at $10 are $21, not $30).
     */
    public void addProduct(Product product, double quantity, BigDecimal unitCost) {
        checkEditable();
        if (product == null || !product.isActive()) {
            throw new IllegalArgumentException("El producto no existe o está inactivo");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que 0");
        }
        //D5: whole quantities for UNIT, ROLL and BOX
        product.checkQuantity(quantity);
        if (!Money.isPositive(unitCost)) {
            throw new IllegalArgumentException("El costo unitario debe ser mayor que 0");
        }

        BigDecimal cost = Money.round(unitCost);
        PurchaseDetail sameCost = findDetail(product, cost);
        if (sameCost == null) {
            details.add(new PurchaseDetail(product, quantity, cost));
        } else {
            sameCost.setQuantity(sameCost.getQuantity() + quantity);
        }
        calculateTotal();
    }

    /**
     * Adds a line read from the data files. It does not check if the product is still
     * active, because the purchase already happened. It only works while the purchase has
     * no number (BR-04). Only FileManager uses it.
     */
    public void restoreDetail(int id, Product product, double quantity, BigDecimal unitCost) {
        checkEditable();
        PurchaseDetail detail = new PurchaseDetail(product, quantity, unitCost);
        detail.setId(id);
        details.add(detail);
    }

    /**
     * Takes out all the lines of the product.
     */
    public void removeProduct(Product product) {
        checkEditable();
        if (!details.removeIf(detail -> detail.getProduct() == product)) {
            throw new IllegalArgumentException("El producto no está en la compra");
        }
        calculateTotal();
    }

    /**
     * Takes out only one line (the same product can have other lines with another cost).
     */
    public void removeDetail(PurchaseDetail detail) {
        checkEditable();
        details.remove(detail);
        calculateTotal();
    }

    public BigDecimal calculateTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (PurchaseDetail detail : details) {
            sum = sum.add(detail.calculateSubtotal());
        }
        total = Money.round(sum);
        return total;
    }

    /**
     * Rejects inactive suppliers and inactive products (FR-03.5, Table B5).
     * The supplier invoice number is optional, so it is not checked here (UC-15).
     */
    public boolean validate() {
        if (supplier == null || !supplier.isActive() || registeredBy == null) {
            return false;
        }
        if (details.isEmpty()) {
            return false;
        }
        for (PurchaseDetail detail : details) {
            if (!detail.validate()) {
                return false;
            }
        }
        return true;
    }

    /**
     * BR-04: a registered purchase (with number) can not be edited.
     */
    private void checkEditable() {
        if (number != 0) {
            throw new IllegalStateException("La compra " + number + " ya está registrada y no puede editarse");
        }
    }

    /**
     * @return the line of the product with that unit cost, or null if there is none
     */
    private PurchaseDetail findDetail(Product product, BigDecimal unitCost) {
        for (PurchaseDetail detail : details) {
            if (detail.getProduct() == product && detail.getUnitCost().compareTo(unitCost) == 0) {
                return detail;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return "Purchase{" + "number=" + number + ", dateTime=" + dateTime + ", registeredBy="
                + (registeredBy == null ? null : registeredBy.getUsername())
                + ", supplier=" + (supplier == null ? null : supplier.getName())
                + ", supplierInvoiceNumber=" + supplierInvoiceNumber + ", details=" + details + ", total=" + total + '}';
    }

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }

    public User getRegisteredBy() {
        return registeredBy;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public String getSupplierInvoiceNumber() {
        return supplierInvoiceNumber;
    }

    /**
     * @return a read-only list of the details
     */
    public List<PurchaseDetail> getDetails() {
        return Collections.unmodifiableList(details);
    }

    public BigDecimal getTotal() {
        return total;
    }
}
