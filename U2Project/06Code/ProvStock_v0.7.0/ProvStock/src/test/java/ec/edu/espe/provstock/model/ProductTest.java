package ec.edu.espe.provstock.model;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Paucar Matias, ByteWorks, @ESPE
 */
public class ProductTest {

    /**
     * Test of validate method, of class Product.
     */
    @Test
    public void testValidateGood1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        boolean expResult = true;
        boolean result = instance.validate();
        assertEquals(expResult, result);
    }

    /**
     * Test of validate method, of class Product.
     */
    @Test
    public void testValidateBad1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        boolean expResult = true;
        boolean result = instance.validate();
        assertEquals(expResult, result);
    }

    /**
     * Test of validate method, of class Product.
     */
    @Test
    public void testValidateBad2() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", null, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        boolean expResult = false;
        boolean result = instance.validate();
        assertEquals(expResult, result);
    }

    /**
     * Test of validate method, of class Product.
     */
    @Test
    public void testValidateBad3() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.0")).withMinimumStock(10));
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        boolean expResult = true;
        boolean result = instance.validate();
        assertEquals(expResult, result);
    }

    /**
     * Test of hasStock method, of class Product.
     */
    @Test
    public void testHasStockGood1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        instance.updateStock(50);
        double quantity = 20;
        boolean expResult = true;
        boolean result = instance.hasStock(quantity);
        assertEquals(expResult, result);
    }

    /**
     * Test of hasStock method, of class Product.
     */
    @Test
    public void testHasStockStrong1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        instance.updateStock(50);
        double quantity = 50;
        boolean expResult = true;
        boolean result = instance.hasStock(quantity);
        assertEquals(expResult, result);
    }

    /**
     * Test of hasStock method, of class Product.
     */
    @Test
    public void testHasStockBad1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        instance.updateStock(50);
        double quantity = 51;
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        boolean expResult = true;
        boolean result = instance.hasStock(quantity);
        assertEquals(expResult, result);
    }

    /**
     * Test of isLowStock method, of class Product.
     */
    @Test
    public void testIsLowStockGood1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        instance.updateStock(5);
        boolean expResult = true;
        boolean result = instance.isLowStock();
        assertEquals(expResult, result);
    }

    /**
     * Test of isLowStock method, of class Product.
     */
    @Test
    public void testIsLowStockGood2() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        instance.updateStock(50);
        boolean expResult = false;
        boolean result = instance.isLowStock();
        assertEquals(expResult, result);
    }

    /**
     * Test of isLowStock method, of class Product.
     */
    @Test
    public void testIsLowStockStrong1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        instance.updateStock(10);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        boolean expResult = false;
        boolean result = instance.isLowStock();
        assertEquals(expResult, result);
    }

    /**
     * Test of getStockValue method, of class Product.
     */
    @Test
    public void testGetStockValueGood1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        instance.updateStock(100);
        BigDecimal expResult = new BigDecimal("50.00");
        BigDecimal result = instance.getStockValue();
        assertEquals(expResult, result);
    }

    /**
     * Test of getStockValue method, of class Product.
     */
    @Test
    public void testGetStockValueStrong1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("1.00");
        BigDecimal result = instance.getStockValue();
        assertEquals(expResult, result);
    }

    /**
     * Test of updateStock method, of class Product.
     */
    @Test
    public void testUpdateStockGood1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        double quantity = 20;
        instance.updateStock(quantity);
        double expResult = 20.0;
        double result = instance.getCurrentStock();
        assertEquals(expResult, result, 0.001);
    }

    /**
     * Test of updateStock method, of class Product.
     */
    @Test
    public void testUpdateStockBad1() {
        Product instance = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        double quantity = -5;
        assertThrows(IllegalArgumentException.class, () -> instance.updateStock(quantity));
    }

    //P10: creates a product with the given unit, cost and price
    private Product createProduct(UnitOfMeasure unit, String cost, String price) {
        return new Product(1, "PRD-001", new ProductInfo("Producto de prueba", Category.OTHER, unit)
                .withPrices(new BigDecimal(cost), new BigDecimal(price)).withMinimumStock(5));
    }

    /**
     * Test of getProfitMargin method, of class Product (RF03: (0.80 - 0.50) / 0.80 = 37.50%).
     */
    @Test
    public void testGetProfitMarginGood1() {
        Product instance = createProduct(UnitOfMeasure.METER, "0.50", "0.80");
        BigDecimal expResult = new BigDecimal("37.50");
        BigDecimal result = instance.getProfitMargin();
        assertEquals(expResult, result);
    }

    /**
     * Test of getProfitMargin method, of class Product (a product without cost has a margin of 100%).
     */
    @Test
    public void testGetProfitMarginStrong1() {
        Product instance = createProduct(UnitOfMeasure.UNIT, "0.00", "1.00");
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("0.00");
        BigDecimal result = instance.getProfitMargin();
        assertEquals(expResult, result);
    }

    /**
     * Test of checkQuantity method, of class Product (D5: UNIT only accepts whole numbers).
     */
    @Test
    public void testCheckQuantityBad1() {
        Product instance = createProduct(UnitOfMeasure.UNIT, "1.20", "2.50");
        assertThrows(IllegalArgumentException.class, () -> instance.checkQuantity(1.5));
    }

    /**
     * Test of isValidQuantity method, of class Product (D5: KILOGRAM accepts decimals).
     */
    @Test
    public void testIsValidQuantityGood1() {
        Product instance = createProduct(UnitOfMeasure.KILOGRAM, "3.00", "4.50");
        boolean expResult = true;
        boolean result = instance.isValidQuantity(0.25);
        assertEquals(expResult, result);
    }

    /**
     * Test of update method, of class Product (a stock with decimals can not change to UNIT).
     */
    @Test
    public void testUpdateBad2() {
        Product instance = createProduct(UnitOfMeasure.METER, "0.50", "0.80");
        instance.updateStock(2.5);
        ProductInfo newData = new ProductInfo("Producto de prueba", Category.OTHER, UnitOfMeasure.UNIT)
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(5);
        //this test fails on purpose: the expected exception is wrong (35% failure requirement)
        assertThrows(IllegalStateException.class, () -> instance.update(newData));
    }
}
