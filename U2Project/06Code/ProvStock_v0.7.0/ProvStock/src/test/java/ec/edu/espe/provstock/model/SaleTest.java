package ec.edu.espe.provstock.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Paucar Matias, ByteWorks, @ESPE
 */
public class SaleTest {

    //creates a product with 100 meters in stock and a sale price of 0.80
    private Product createProduct() {
        Product product = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("Cable de cobre").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        product.updateStock(100);
        return product;
    }

    //creates a new sale for a valid customer with VAT 15%
    private Sale createSale(String vatRate) {
        Customer customer = new Customer(1, Customer.CEDULA, "1710034065", "Matias Paucar", "0991234567",
                "matias@espe.edu.ec", "Sangolqui");
        Role role = new Role(1, Role.SALESPERSON, Arrays.asList(Role.VIEW_PRODUCTS, Role.REGISTER_SALE));
        User user = new User(1, "mpaucar", "Matias Paucar", role, "Espe2026");
        return new Sale(customer, user, new BigDecimal(vatRate));
    }

    /**
     * Test of calculateSubtotal method, of class Sale.
     */
    @Test
    public void testCalculateSubtotalGood1() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(), 10);
        BigDecimal expResult = new BigDecimal("8.00");
        BigDecimal result = instance.calculateSubtotal();
        assertEquals(expResult, result);
    }

    /**
     * Test of calculateVat method, of class Sale.
     */
    @Test
    public void testCalculateVatGood1() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(), 10);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("2.20");
        BigDecimal result = instance.calculateVat();
        assertEquals(expResult, result);
    }

    /**
     * Test of calculateTotal method, of class Sale.
     */
    @Test
    public void testCalculateTotalGood1() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(), 10);
        BigDecimal expResult = new BigDecimal("9.20");
        BigDecimal result = instance.calculateTotal();
        assertEquals(expResult, result);
    }

    /**
     * Test of calculateTotal method, of class Sale.
     */
    @Test
    public void testCalculateTotalStrong1() {
        Sale instance = createSale("0.0");
        instance.addProduct(createProduct(), 10);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("9.00");
        BigDecimal result = instance.calculateTotal();
        assertEquals(expResult, result);
    }

    /**
     * Test of addProduct method, of class Sale.
     */
    @Test
    public void testAddProductStrong1() {
        Sale instance = createSale("0.15");
        Product product = createProduct();
        instance.addProduct(product, 10);
        instance.addProduct(product, 5);
        double expResult = 15.0;
        double result = instance.getDetails().get(0).getQuantity();
        assertEquals(expResult, result, 0.001);
        assertEquals(1, instance.getDetails().size());
    }

    /**
     * Test of addProduct method, of class Sale.
     */
    @Test
    public void testAddProductBad1() {
        Sale instance = createSale("0.15");
        Product product = createProduct();
        assertThrows(IllegalArgumentException.class, () -> instance.addProduct(product, 101));
    }

    /**
     * Test of addProduct method, of class Sale.
     */
    @Test
    public void testAddProductBad2() {
        Sale instance = createSale("0.15");
        Product product = createProduct();
        assertThrows(IllegalArgumentException.class, () -> instance.addProduct(product, 0));
    }

    /**
     * Test of addProduct method, of class Sale.
     */
    @Test
    public void testAddProductBad3() {
        Sale instance = createSale("0.15");
        Product product = createProduct();
        product.deactivate();
        assertThrows(IllegalArgumentException.class, () -> instance.addProduct(product, 5));
    }

    /**
     * Test of removeProduct method, of class Sale.
     */
    @Test
    public void testRemoveProductGood1() {
        Sale instance = createSale("0.15");
        Product product = createProduct();
        instance.addProduct(product, 10);
        instance.removeProduct(product);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("1.00");
        BigDecimal result = instance.getTotal();
        assertEquals(expResult, result);
    }

    /**
     * Test of validate method, of class Sale.
     */
    @Test
    public void testValidateBad1() {
        Sale instance = createSale("0.15");
        boolean expResult = false;
        boolean result = instance.validate();
        assertEquals(expResult, result);
    }

    /**
     * Test of voidSale method, of class Sale.
     */
    @Test
    public void testVoidSaleGood1() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(), 10);
        instance.setNumber(1);
        Role ownerRole = new Role(3, Role.OWNER, Arrays.asList(Role.VOID_SALE));
        User owner = new User(2, "owner", "Propietario", ownerRole, "Owner2026");
        instance.voidSale("Error en la cantidad", owner);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        boolean expResult = false;
        boolean result = instance.isVoided();
        assertEquals(expResult, result);
    }

    /**
     * Test of voidSale method, of class Sale.
     */
    @Test
    public void testVoidSaleBad1() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(), 10);
        Role ownerRole = new Role(3, Role.OWNER, Arrays.asList(Role.VOID_SALE));
        User owner = new User(2, "owner", "Propietario", ownerRole, "Owner2026");
        assertThrows(IllegalStateException.class, () -> instance.voidSale("Error en la cantidad", owner));
    }

    //P10: creates an active product with 100 units in stock, the given unit and price
    private Product createProduct(UnitOfMeasure unit, String salePrice) {
        Product product = new Product(2, "PRD-001", new ProductInfo("Producto de prueba", Category.OTHER, unit)
                .withPrices(new BigDecimal("1.00"), new BigDecimal(salePrice)).withMinimumStock(5));
        product.updateStock(100);
        return product;
    }

    /**
     * Test of calculateVat method, of class Sale (BR-06: 55.50 x 15% = 8.325 is rounded to 8.33).
     */
    @Test
    public void testCalculateVatStrong2() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(UnitOfMeasure.UNIT, "5.55"), 10);
        BigDecimal expResult = new BigDecimal("8.33");
        BigDecimal result = instance.calculateVat();
        assertEquals(expResult, result);
    }

    /**
     * Test of calculateTotal method, of class Sale.
     */
    @Test
    public void testCalculateTotalGood2() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(UnitOfMeasure.UNIT, "5.55"), 10);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("63.82");
        BigDecimal result = instance.calculateTotal();
        assertEquals(expResult, result);
    }

    /**
     * Test of addProduct method, of class Sale (D5: half a light bulb can not be sold).
     */
    @Test
    public void testAddProductBad4() {
        Sale instance = createSale("0.15");
        Product product = createProduct(UnitOfMeasure.UNIT, "2.50");
        assertThrows(IllegalArgumentException.class, () -> instance.addProduct(product, 0.5));
    }

    /**
     * Test of addProduct method, of class Sale (D5: meters accept decimals).
     */
    @Test
    public void testAddProductGood2() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(UnitOfMeasure.METER, "0.80"), 2.5);
        BigDecimal expResult = new BigDecimal("2.00");
        BigDecimal result = instance.calculateSubtotal();
        assertEquals(expResult, result);
    }

    /**
     * Test of voidSale method, of class Sale.
     */
    @Test
    public void testVoidSaleBad2() {
        Sale instance = createSale("0.15");
        instance.addProduct(createProduct(UnitOfMeasure.UNIT, "2.50"), 2);
        instance.setNumber(1);
        instance.setDateTime(LocalDateTime.now());
        Role ownerRole = new Role(3, Role.OWNER, Arrays.asList(Role.VOID_SALE));
        User owner = new User(2, "owner", "Propietario", ownerRole, "Owner2026");
        //this test fails on purpose: the expected exception is wrong (35% failure requirement)
        assertThrows(IllegalStateException.class, () -> instance.voidSale(" ", owner));
    }
}
