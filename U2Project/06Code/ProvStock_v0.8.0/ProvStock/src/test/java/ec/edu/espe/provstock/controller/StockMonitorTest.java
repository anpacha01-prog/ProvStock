package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Pachacama Andres, ByteWorks, @ESPE
 */
public class StockMonitorTest {

    //a breaker that costs 4.50, with minimum stock 10 and the given stock
    private static Product createProduct(double stock) {
        Product product = new Product(0, "PRO-001", new ProductInfo("Breaker 20A", Category.PROTECTION_DEVICES,
                UnitOfMeasure.UNIT).withPrices(new BigDecimal("4.50"), new BigDecimal("7.80")).withMinimumStock(10));
        product.updateStock(stock);
        return product;
    }

    /**
     * Test of getSuggestedOrderQuantity method, of class Product (RF08: 2 x 10 - 8 = 12).
     */
    @Test
    public void testGetSuggestedOrderQuantityGood1() {
        Product product = createProduct(8);
        double expResult = 12.0;
        double result = product.getSuggestedOrderQuantity();
        assertEquals(expResult, result, 0.001);
    }

    /**
     * Test of getSuggestedOrderQuantity method, of class Product (RF08: never negative).
     */
    @Test
    public void testGetSuggestedOrderQuantityStrong1() {
        Product product = createProduct(25);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        double expResult = 5.0;
        double result = product.getSuggestedOrderQuantity();
        assertEquals(expResult, result, 0.001);
    }

    /**
     * Test of getTotalEstimatedOrderCost method, of class StockMonitor (RF08: 12 x 4.50 = 54.00).
     */
    @Test
    public void testGetTotalEstimatedOrderCostGood1() {
        AccessManager accessManager = new AccessManager();
        accessManager.login("owner", "Owner2026");
        ProductCatalog catalog = new ProductCatalog(accessManager);
        catalog.registerProduct(createProduct(8));
        StockMonitor instance = new StockMonitor(catalog);
        BigDecimal expResult = new BigDecimal("54.00");
        BigDecimal result = instance.getTotalEstimatedOrderCost();
        assertEquals(expResult, result);
    }
}
