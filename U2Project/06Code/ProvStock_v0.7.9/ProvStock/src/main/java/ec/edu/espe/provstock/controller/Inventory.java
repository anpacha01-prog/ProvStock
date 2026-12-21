package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.MovementType;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseDetail;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleDetail;
import ec.edu.espe.provstock.model.StockMovement;
import ec.edu.espe.provstock.model.User;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The only class that changes the stock; it records every movement (UC-11 to UC-13). (RF05)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class Inventory {

    public static final String INITIAL_INVENTORY = "Inventario inicial";

    private List<StockMovement> movements;

    //CC-08, UML-04: products that reached their minimum stock in the last operation
    private final List<Product> lastAlerts = new ArrayList<>();

    //directed associations to other control classes (note N8 of the UML Design Specification)
    private final StockMonitor stockMonitor;
    private final ProductCatalog productCatalog;
    private IdGenerator idGenerator = IdGenerator.IN_MEMORY;

    public Inventory(StockMonitor stockMonitor, ProductCatalog productCatalog) {
        this.movements = new ArrayList<>();
        this.stockMonitor = stockMonitor;
        this.productCatalog = productCatalog;
    }

    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    /**
     * Asks for the ids of the next movements, before the stock changes.
     */
    private int reserveMovementIds(int count) {
        return idGenerator.reserve("stockMovement", IdGenerator.highest(movements, StockMovement::getId), count);
    }

    /**
     * Takes out of the stock the products of a sale.
     */
    public void registerSaleMovements(Sale sale) {
        lastAlerts.clear();
        //first we check all the products, so the stock is not changed only in part
        for (SaleDetail detail : sale.getDetails()) {
            if (!detail.getProduct().hasStock(detail.getQuantity())) {
                throw new IllegalArgumentException("Stock insuficiente de " + detail.getProduct().getName());
            }
        }
        int id = reserveMovementIds(sale.getDetails().size());
        for (SaleDetail detail : sale.getDetails()) {
            applyMovement(new StockMovement(id++, detail.getProduct(), MovementType.SALE,
                    -detail.getQuantity(), sale, null, sale.getRegisteredBy(), null));
        }
    }

    /**
     * Adds to the stock the products of a purchase and updates their purchase cost (weighted average).
     */
    public void registerPurchaseMovements(Purchase purchase) {
        lastAlerts.clear();
        int id = reserveMovementIds(purchase.getDetails().size());
        for (PurchaseDetail detail : purchase.getDetails()) {
            detail.getProduct().averagePurchaseCost(detail.getQuantity(), detail.getUnitCost());
            applyMovement(new StockMovement(id++, detail.getProduct(), MovementType.PURCHASE,
                    detail.getQuantity(), null, purchase, purchase.getRegisteredBy(), null));
        }
    }

    /**
     * Returns to the stock the products of a voided sale.
     */
    public void restoreSaleStock(Sale sale) {
        lastAlerts.clear();
        if (!sale.isVoided()) {
            throw new IllegalStateException("Solo se restaura el stock de una venta anulada");
        }
        int id = reserveMovementIds(sale.getDetails().size());
        for (SaleDetail detail : sale.getDetails()) {
            applyMovement(new StockMovement(id++, detail.getProduct(), MovementType.VOIDED_SALE,
                    detail.getQuantity(), sale, null, sale.getVoidedBy(), sale.getVoidReason()));
        }
    }

    /**
     * UC-07: registers a new product and loads its initial stock with an adjustment
     * (AS-05, FR-05.4). The data is checked before the product is registered, so a product
     * is never left registered without the stock that the user wrote.
     */
    public void registerProduct(Product product, double initialStock, User user) {
        if (product == null) {
            throw new IllegalArgumentException("Los datos del producto no son válidos");
        }
        if (initialStock < 0) {
            throw new IllegalArgumentException("El stock inicial no puede ser negativo");
        }
        product.checkQuantity(initialStock);
        if (initialStock > 0 && (user == null || !user.hasPermission(Role.ADJUST_STOCK))) {
            throw new SecurityException("No tiene permiso para cargar el stock inicial");
        }
        productCatalog.registerProduct(product);
        if (initialStock > 0) {
            adjustStock(product, initialStock, INITIAL_INVENTORY, user);
        }
    }

    /**
     * Manual adjustment (UC-13). A positive quantity adds stock and a negative one takes it out.
     * The initial stock is loaded with the reason "Inventario inicial" (AS-05, FR-05.4).
     */
    public void adjustStock(Product product, double quantity, String reason, User user) {
        lastAlerts.clear();
        //sensitive operation: the permission is checked again (NFR-02)
        if (user == null || !user.hasPermission(Role.ADJUST_STOCK)) {
            throw new SecurityException("No tiene permiso para ajustar el stock");
        }
        if (product == null || !product.isActive() || !productCatalog.isRegistered(product.getCode())
                || productCatalog.findByCode(product.getCode()) != product) {
            throw new IllegalArgumentException("El producto no existe o está inactivo");
        }
        if (quantity == 0) {
            throw new IllegalArgumentException("La cantidad del ajuste no puede ser 0");
        }
        product.checkQuantity(quantity);
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El motivo del ajuste es obligatorio");
        }
        applyMovement(new StockMovement(reserveMovementIds(1), product, MovementType.ADJUSTMENT,
                quantity, null, null, user, reason));
    }

    /**
     * Rebuilds the stock of every product from the movements read from the data files.
     * The products must start with stock 0; each movement is applied again in order, so
     * the stock is saved only once: as the sum of its movements (FR-03.3).
     */
    public void restoreMovements(List<StockMovement> savedMovements) {
        movements = new ArrayList<>();
        for (StockMovement movement : savedMovements) {
            //N4: Inventory is the only class that calls Product.updateStock()
            movement.getProduct().updateStock(movement.getQuantity());
            movements.add(movement);
        }
    }

    /**
     * @return all the movements (needed to save them in a file)
     */
    public List<StockMovement> getAllMovements() {
        return Collections.unmodifiableList(movements);
    }

    public List<Product> getStockOverview() {
        return productCatalog.getActiveProducts();
    }

    public List<StockMovement> getMovementsByProduct(Product product) {
        List<StockMovement> result = new ArrayList<>();
        for (StockMovement movement : movements) {
            if (movement.getProduct() == product) {
                result.add(movement);
            }
        }
        return result;
    }

    /**
     * UC-11 includes UC-17: after every change the minimum stock is checked.
     */
    private void applyMovement(StockMovement movement) {
        if (!movement.validate()) {
            throw new IllegalArgumentException("El movimiento de stock no es válido");
        }
        //N4: Inventory is the only class that calls Product.updateStock()
        movement.getProduct().updateStock(movement.getQuantity());
        movements.add(movement);
        //CC-08: the result of the check is used: the product is kept as a new alert
        if (stockMonitor.checkProduct(movement.getProduct()) && !lastAlerts.contains(movement.getProduct())) {
            lastAlerts.add(movement.getProduct());
        }
    }

    /**
     * UC-17: the products that were left at or below their minimum stock by the last
     * operation (sale, purchase, void or adjustment), so the menu can warn the user.
     */
    public List<Product> getLastAlerts() {
        return Collections.unmodifiableList(lastAlerts);
    }
}
