package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import ec.edu.espe.provstock.model.User;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Paucar Matias, ByteWorks, @ESPE
 */
public class InventoryTest {

    //P4 (D6): the control classes check permissions, so the tests log in as the owner
    private static AccessManager ownerSession() {
        AccessManager accessManager = new AccessManager();
        accessManager.login("owner", "Owner2026");
        return accessManager;
    }

    private ProductCatalog catalog;
    private Inventory instance;
    private Product product;

    //creates the catalog, the inventory and one registered product
    private void createInventory() {
        catalog = new ProductCatalog(ownerSession());
        instance = new Inventory(new StockMonitor(catalog), catalog);
        product = new Product(0, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        catalog.registerProduct(product);
    }

    /**
     * Test of adjustStock method, of class Inventory.
     */
    @Test
    public void testAdjustStockGood1() {
        createInventory();
        Role role = new Role(2, Role.WAREHOUSE_CLERK, Arrays.asList(Role.ADJUST_STOCK));
        User user = new User(1, "cparra", "Carlos Parra", role, "Bodega2026");
        instance.adjustStock(product, 30, "Conteo fisico", user);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        double expResult = 31.0;
        double result = product.getCurrentStock();
        assertEquals(expResult, result, 0.001);
    }

    /**
     * Test of adjustStock method, of class Inventory.
     */
    @Test
    public void testAdjustStockBad1() {
        createInventory();
        Role role = new Role(1, Role.SALESPERSON, Arrays.asList(Role.VIEW_PRODUCTS, Role.REGISTER_SALE));
        User user = new User(1, "mpaucar", "Matias Paucar", role, "Espe2026");
        assertThrows(SecurityException.class, () -> instance.adjustStock(product, 30, "Conteo fisico", user));
    }

    //P10: a product sold by unit that is not registered yet
    private Product createUnitProduct() {
        return new Product(0, "ILU-001", new ProductInfo("Foco LED 9W", Category.LIGHTING, UnitOfMeasure.UNIT)
                .withPrices(new BigDecimal("1.20"), new BigDecimal("2.50")).withMinimumStock(20));
    }

    private User createOwner() {
        Role role = new Role(3, Role.OWNER, Arrays.asList(Role.ADJUST_STOCK));
        return new User(1, "owner", "Propietario", role, "Owner2026");
    }

    /**
     * Test of registerProduct method, of class Inventory (D5: the initial stock of a UNIT product is whole).
     */
    @Test
    public void testRegisterProductBad1() {
        createInventory();
        Product unitProduct = createUnitProduct();
        User owner = createOwner();
        assertThrows(IllegalArgumentException.class, () -> instance.registerProduct(unitProduct, 2.5, owner));
    }

    /**
     * Test of registerProduct method, of class Inventory (the initial stock is one movement).
     */
    @Test
    public void testRegisterProductGood1() {
        createInventory();
        Product unitProduct = createUnitProduct();
        instance.registerProduct(unitProduct, 30, createOwner());
        double expResult = 30.0;
        double result = unitProduct.getCurrentStock();
        assertEquals(expResult, result, 0.001);
        assertEquals(1, instance.getMovementsByProduct(unitProduct).size());
    }

    /**
     * Test of getLastAlerts method, of class Inventory (CC-08: the result of checkProduct is used).
     */
    @Test
    public void testGetLastAlertsGood1() {
        createInventory();
        instance.adjustStock(product, 5, "Conteo fisico", createOwner());
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        int expResult = 0;
        int result = instance.getLastAlerts().size();
        assertEquals(expResult, result);
    }
}
