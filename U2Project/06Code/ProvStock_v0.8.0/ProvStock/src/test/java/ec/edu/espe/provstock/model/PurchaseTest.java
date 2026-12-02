package ec.edu.espe.provstock.model;

import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Paucar Matias, ByteWorks, @ESPE
 */
public class PurchaseTest {

    //creates an active product without stock
    private Product createProduct(String code, double purchaseCost, double salePrice) {
        return new Product(1, code, new ProductInfo("Producto " + code, Category.CABLES, UnitOfMeasure.METER)
                .withDescription("").withBrand("Incable").withLocation("A1")
                .withPrices(BigDecimal.valueOf(purchaseCost), BigDecimal.valueOf(salePrice)).withMinimumStock(10));
    }

    //creates a new purchase for a valid supplier
    private Purchase createPurchase(String invoiceNumber) {
        Supplier supplier = new Supplier(1, "1790011674001", "Electro Andes S.A.", "Carlos Parra", "022345678",
                "ventas@electroandes.com", "Quito");
        Role role = new Role(2, Role.WAREHOUSE_CLERK, Arrays.asList(Role.REGISTER_PURCHASE));
        User user = new User(1, "cparra", "Carlos Parra", role, "Bodega2026");
        return new Purchase(supplier, user, invoiceNumber);
    }

    /**
     * Test of calculateTotal method, of class Purchase.
     */
    @Test
    public void testCalculateTotalGood1() {
        Purchase instance = createPurchase("001-001-000123");
        instance.addProduct(createProduct("CAB-001", 0.45, 0.80), 100, new BigDecimal("0.45"));
        instance.addProduct(createProduct("INT-001", 2.00, 3.50), 10, new BigDecimal("2.00"));
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("66.00");
        BigDecimal result = instance.calculateTotal();
        assertEquals(expResult, result);
    }

    /**
     * Test of addProduct method, of class Purchase.
     */
    @Test
    public void testAddProductStrong1() {
        Purchase instance = createPurchase("001-001-000123");
        Product product = createProduct("CAB-001", 0.45, 0.80);
        instance.addProduct(product, 100, new BigDecimal("0.45"));
        instance.addProduct(product, 50, new BigDecimal("0.50"));
        BigDecimal expResult = new BigDecimal("75.00");
        BigDecimal result = instance.getTotal();
        assertEquals(expResult, result);
        assertEquals(1, instance.getDetails().size());
    }

    /**
     * Test of addProduct method, of class Purchase.
     */
    @Test
    public void testAddProductBad1() {
        Purchase instance = createPurchase("001-001-000123");
        Product product = createProduct("CAB-001", 0.45, 0.80);
        assertThrows(IllegalArgumentException.class, () -> instance.addProduct(product, 100, new BigDecimal("-0.45")));
    }

    /**
     * Test of validate method, of class Purchase.
     */
    @Test
    public void testValidateGood1() {
        Purchase instance = createPurchase("001-001-000123");
        instance.addProduct(createProduct("CAB-001", 0.45, 0.80), 100, new BigDecimal("0.45"));
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        boolean expResult = false;
        boolean result = instance.validate();
        assertEquals(expResult, result);
    }

    /**
     * Test of addProduct method, of class Purchase.
     * BR-02: a unit cost of 0 is rejected.
     */
    @Test
    public void testAddProductBad2() {
        Purchase instance = createPurchase("001-001-000123");
        Product product = createProduct("CAB-001", 0.45, 0.80);
        assertThrows(IllegalArgumentException.class, () -> instance.addProduct(product, 100, new BigDecimal("0")));
    }

    /**
     * Test of validate method, of class Purchase.
     * UC-15: the supplier invoice number is optional.
     */
    @Test
    public void testValidateGood2() {
        Purchase instance = createPurchase("");
        instance.addProduct(createProduct("CAB-001", 0.45, 0.80), 100, new BigDecimal("0.45"));
        boolean expResult = true;
        boolean result = instance.validate();
        assertEquals(expResult, result);
    }

    /**
     * Test of validate method, of class Purchase.
     * A purchase without products is not valid.
     */
    @Test
    public void testValidateBad1() {
        Purchase instance = createPurchase("001-001-000123");
        boolean expResult = false;
        boolean result = instance.validate();
        assertEquals(expResult, result);
    }

    //P10: creates an active product with the given unit of measure
    private Product createProduct(String code, UnitOfMeasure unit) {
        return new Product(1, code, new ProductInfo("Producto " + code, Category.OTHER, unit)
                .withPrices(new BigDecimal("4.00"), new BigDecimal("6.00")).withMinimumStock(1));
    }

    /**
     * Test of addProduct method, of class Purchase (D5: boxes are bought in whole numbers).
     */
    @Test
    public void testAddProductBad3() {
        Purchase instance = createPurchase("001-001-000124");
        Product product = createProduct("CAJ-001", UnitOfMeasure.BOX);
        assertThrows(IllegalArgumentException.class, () -> instance.addProduct(product, 1.5, new BigDecimal("4.00")));
    }

    /**
     * Test of calculateTotal method, of class Purchase (the unit cost is kept with 2 decimals).
     */
    @Test
    public void testCalculateTotalStrong2() {
        Purchase instance = createPurchase("001-001-000125");
        instance.addProduct(createProduct("CAB-009", UnitOfMeasure.METER), 3, new BigDecimal("0.335"));
        BigDecimal expResult = new BigDecimal("1.02");
        BigDecimal result = instance.calculateTotal();
        assertEquals(expResult, result);
    }

    /**
     * Test of addProduct method, of class Purchase (D5: kilograms accept decimals).
     */
    @Test
    public void testAddProductGood1() {
        Purchase instance = createPurchase("001-001-000126");
        instance.addProduct(createProduct("CLA-001", UnitOfMeasure.KILOGRAM), 2.5, new BigDecimal("4.00"));
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("10.50");
        BigDecimal result = instance.getTotal();
        assertEquals(expResult, result);
    }
}
