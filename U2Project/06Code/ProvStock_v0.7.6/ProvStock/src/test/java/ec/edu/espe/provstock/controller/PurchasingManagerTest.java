package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.Supplier;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Paucar Matias, ByteWorks, @ESPE
 */
public class PurchasingManagerTest {

    private AccessManager accessManager;
    private PurchasingManager instance;
    private Product product;

    //creates the managers, logs in as owner and registers one product without stock
    private void createPurchasingManager() {
        accessManager = new AccessManager();
        accessManager.login("owner", "Owner2026");
        ProductCatalog catalog = new ProductCatalog(accessManager);
        instance = new PurchasingManager(new Inventory(new StockMonitor(catalog), catalog), accessManager);
        product = new Product(0, "PRO-001", new ProductInfo("Breaker 20A", Category.PROTECTION_DEVICES,
                UnitOfMeasure.UNIT).withPrices(new BigDecimal("4.50"), new BigDecimal("7.80")).withMinimumStock(10));
        catalog.registerProduct(product);
    }

    private Supplier createSupplier() {
        return new Supplier(0, "1790011674001", "Electro Andes S.A.", "Carlos Parra", "", "", "Quito");
    }

    /**
     * Test of registerPurchase method, of class PurchasingManager (UC-15 includes UC-11).
     */
    @Test
    public void testRegisterPurchaseGood1() {
        createPurchasingManager();
        Supplier supplier = createSupplier();
        instance.registerSupplier(supplier);
        Purchase purchase = new Purchase(supplier, accessManager.getCurrentUser(), "");
        purchase.addProduct(product, 50, new BigDecimal("4.50"));
        instance.registerPurchase(purchase);
        double expResult = 50.0;
        double result = product.getCurrentStock();
        assertEquals(expResult, result, 0.001);
        assertEquals(new BigDecimal("225.00"), purchase.getTotal());
    }

    /**
     * Test of registerSupplier method, of class PurchasingManager (the RUC is checked).
     */
    @Test
    public void testRegisterSupplierBad1() {
        createPurchasingManager();
        Supplier supplier = new Supplier(0, "1234567890001", "Proveedor falso", "", "", "", "");
        assertThrows(IllegalArgumentException.class, () -> instance.registerSupplier(supplier));
    }
}
