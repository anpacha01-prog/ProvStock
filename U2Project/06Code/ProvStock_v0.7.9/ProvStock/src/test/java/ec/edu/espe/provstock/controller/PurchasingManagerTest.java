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

    private Purchase buy(Supplier supplier, String invoice, double quantity, String unitCost) {
        Purchase purchase = new Purchase(supplier, accessManager.getCurrentUser(), invoice);
        purchase.addProduct(product, quantity, new BigDecimal(unitCost));
        instance.registerPurchase(purchase);
        return purchase;
    }

    /**
     * Test of registerPurchase method (Unit 2 inspection, item 9, error 11): the invoice F1 of the
     * same supplier is rejected the second time and the stock is added only once.
     */
    @Test
    public void testRegisterPurchaseBad1() {
        createPurchasingManager();
        Supplier supplier = createSupplier();
        instance.registerSupplier(supplier);
        buy(supplier, "F1", 10, "4.50");
        assertThrows(IllegalArgumentException.class, () -> buy(supplier, " f1 ", 10, "4.50"));
        assertEquals(10.0, product.getCurrentStock(), 0.001);
    }

    /**
     * Test of registerPurchase method: another supplier can have the same number, and the
     * purchases without invoice are not compared.
     */
    @Test
    public void testRegisterPurchaseStrong1() {
        createPurchasingManager();
        Supplier supplier = createSupplier();
        Supplier other = new Supplier(0, "0992345678001", "Distribuidora del Pacifico", "", "", "", "");
        instance.registerSupplier(supplier);
        instance.registerSupplier(other);
        buy(supplier, "F1", 1, "4.50");
        buy(other, "F1", 1, "4.50");
        buy(supplier, "", 1, "4.50");
        buy(supplier, "", 1, "4.50");
        assertEquals(4, instance.getPurchases(null, null).size());
    }

    /**
     * Test of registerPurchase method (Unit 2 inspection, item 10, error 8): the purchase cost is
     * the weighted average, (10 x 4.50 + 30 x 6.50) / 40 = 6.00.
     */
    @Test
    public void testRegisterPurchaseGood2() {
        createPurchasingManager();
        Supplier supplier = createSupplier();
        instance.registerSupplier(supplier);
        buy(supplier, "F1", 10, "4.50");
        buy(supplier, "F2", 30, "6.50");
        assertEquals(new BigDecimal("6.00"), product.getPurchaseCost());
    }

    /**
     * Test of searchPurchases method: by supplier and invoice, the newest first.
     */
    @Test
    public void testSearchPurchasesGood1() {
        createPurchasingManager();
        Supplier supplier = createSupplier();
        instance.registerSupplier(supplier);
        buy(supplier, "001-100", 1, "4.50");
        Purchase last = buy(supplier, "001-101", 1, "4.50");
        assertEquals(last, instance.searchPurchases(null, null, supplier, "").get(0));
        assertEquals(1, instance.searchPurchases(null, null, null, "101").size());
    }
}
