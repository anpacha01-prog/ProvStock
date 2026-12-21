package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Supplier;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import ec.edu.espe.provstock.model.User;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests of the option Reactivar and the data of the products (Unit 2 inspection, items 9.3, 9.5
 * and 10).
 *
 * @author Parra Carlos, ByteWorks, @ESPE
 */
public class ReactivateTest {

    private AccessManager accessManager;
    private ProductCatalog catalog;

    @BeforeEach
    public void createManagers() {
        accessManager = new AccessManager();
        accessManager.login("owner", AccessManager.DEFAULT_OWNER_PASSWORD);
        catalog = new ProductCatalog(accessManager);
    }

    private Product createProduct(String cost, String price, double minimumStock) {
        return new Product(0, "CAB-001", new ProductInfo("Cable", Category.CABLES, UnitOfMeasure.METER)
                .withPrices(new BigDecimal(cost), new BigDecimal(price)).withMinimumStock(minimumStock));
    }

    /**
     * Test of reactivateProduct method, of class ProductCatalog.
     */
    @Test
    public void testReactivateProductGood1() {
        Product product = createProduct("0.45", "0.80", 10);
        catalog.registerProduct(product);
        catalog.deactivateProduct(product);
        catalog.reactivateProduct(product);
        assertTrue(product.isActive());
    }

    /**
     * Test of registerProduct method: the message says that the code belongs to an inactive product.
     */
    @Test
    public void testRegisterProductBad1() {
        Product product = createProduct("0.45", "0.80", 10);
        catalog.registerProduct(product);
        catalog.deactivateProduct(product);
        Exception error = assertThrows(IllegalArgumentException.class,
                () -> catalog.registerProduct(createProduct("0.45", "0.80", 10)));
        assertTrue(error.getMessage().contains("Reactivar"));
    }

    /**
     * Test of reactivateCustomer method, of class CustomerManager: only the owner can do it.
     */
    @Test
    public void testReactivateCustomerStrong1() {
        CustomerManager customers = new CustomerManager(accessManager);
        Customer customer = new Customer(0, Customer.CEDULA, "1712345675", "Juan Pérez", "", "", "");
        customers.registerCustomer(customer);
        customers.deactivateCustomer(customer);
        accessManager.createUser("vendedor", "María López", accessManager.findRole(Role.SALESPERSON), "Temporal1");
        accessManager.login("vendedor", "Temporal1");
        assertThrows(SecurityException.class, () -> customers.reactivateCustomer(customer));
        accessManager.login("owner", AccessManager.DEFAULT_OWNER_PASSWORD);
        customers.reactivateCustomer(customer);
        assertTrue(customer.isActive());
    }

    /**
     * Test of reactivateSupplier method, of class PurchasingManager.
     */
    @Test
    public void testReactivateSupplierGood1() {
        PurchasingManager purchasing = new PurchasingManager(new Inventory(new StockMonitor(catalog), catalog),
                accessManager);
        Supplier supplier = new Supplier(0, "1790011674001", "Electro Andes S.A.", "", "", "", "");
        purchasing.registerSupplier(supplier);
        purchasing.deactivateSupplier(supplier);
        purchasing.reactivateSupplier(supplier);
        assertEquals(1, purchasing.searchSuppliers("andes").size());
    }

    /**
     * Test of reactivateUser method, of class AccessManager: the user can log in again.
     */
    @Test
    public void testReactivateUserGood1() {
        User user = accessManager.createUser("bodeguero", "Pedro Ramírez",
                accessManager.findRole(Role.WAREHOUSE_CLERK), "Temporal1");
        accessManager.deactivateUser(user);
        accessManager.reactivateUser(user);
        assertTrue(accessManager.login("bodeguero", "Temporal1"));
    }

    /**
     * Test of registerProduct method: NaN and Infinity are not a minimum stock.
     */
    @Test
    public void testRegisterProductBad2() {
        assertThrows(IllegalArgumentException.class,
                () -> catalog.registerProduct(createProduct("0.45", "0.80", Double.NaN)));
        assertThrows(IllegalArgumentException.class,
                () -> catalog.registerProduct(createProduct("0.45", "0.80", Double.POSITIVE_INFINITY)));
    }

    /**
     * Test of findDataError method, of class Product: the message for a price of $0.00.
     */
    @Test
    public void testFindDataErrorBad1() {
        assertEquals("El precio de venta debe ser mayor que 0", createProduct("0.45", "0.00", 10).findDataError());
    }

    /**
     * Test of isSoldBelowCost method, of class Product: it is allowed, but the window warns.
     */
    @Test
    public void testIsSoldBelowCostStrong1() {
        Product product = createProduct("5.00", "4.00", 10);
        assertTrue(product.isSoldBelowCost());
        catalog.registerProduct(product);
        assertTrue(catalog.isRegistered("CAB-001"));
    }
}
