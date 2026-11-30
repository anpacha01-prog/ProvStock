package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleFilter;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Paucar Matias, ByteWorks, @ESPE
 */
public class SalesManagerTest {

    private ProductCatalog catalog;
    private AccessManager accessManager;
    private SalesManager instance;
    private Product product;

    //creates the managers, logs in as owner and registers one product with 100 units
    private void createSalesManager() {
        accessManager = new AccessManager();
        accessManager.login("owner", "Owner2026");
        catalog = new ProductCatalog(accessManager);
        Inventory inventory = new Inventory(new StockMonitor(catalog), catalog);
        instance = new SalesManager(inventory, new CustomerManager(accessManager), accessManager);
        product = new Product(0, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES, UnitOfMeasure.METER)
                .withDescription("").withBrand("Incable").withLocation("A1")
                .withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        catalog.registerProduct(product);
        product.updateStock(100);
    }

    /**
     * Test of registerSale method, of class SalesManager.
     */
    @Test
    public void testRegisterSaleGood1() {
        createSalesManager();
        Sale sale = instance.createSale(null);
        sale.addProduct(product, 10);
        instance.registerSale(sale);
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        double expResult = 91.0;
        double result = product.getCurrentStock();
        assertEquals(expResult, result, 0.001);
        assertEquals(1, sale.getNumber());
    }

    /**
     * Test of updateVatRate method, of class SalesManager.
     */
    @Test
    public void testUpdateVatRateBad1() {
        createSalesManager();
        BigDecimal newRate = new BigDecimal("1.5");
        assertThrows(IllegalArgumentException.class, () -> instance.updateVatRate(newRate));
    }

    //P10: the owner creates the salesperson "mpaucar" and registers a sale of 2 units for each one
    private Sale registerSale() {
        Sale sale = instance.createSale(null);
        sale.addProduct(product, 2);
        instance.registerSale(sale);
        return sale;
    }

    private void createSalesperson() {
        accessManager.createUser("mpaucar", "Matias Paucar", accessManager.findRole(Role.SALESPERSON), "Espe2026");
    }

    private void loginAs(String username, String password) {
        accessManager.logout();
        accessManager.login(username, password);
    }

    /**
     * Test of voidSale method, of class SalesManager (OI-06: a salesperson voids an own sale of today).
     */
    @Test
    public void testVoidSaleGood1() {
        createSalesManager();
        createSalesperson();
        loginAs("mpaucar", "Espe2026");
        Sale sale = registerSale();
        instance.voidSale(sale, "Error en la cantidad");
        boolean expResult = true;
        boolean result = sale.isVoided();
        assertEquals(expResult, result);
    }

    /**
     * Test of voidSale method, of class SalesManager (OI-06: not a sale of another user).
     */
    @Test
    public void testVoidSaleBad1() {
        createSalesManager();
        createSalesperson();
        Sale ownerSale = registerSale();
        loginAs("mpaucar", "Espe2026");
        assertThrows(SecurityException.class, () -> instance.voidSale(ownerSale, "Error"));
    }

    /**
     * Test of voidSale method, of class SalesManager (OI-06: only the sales of the same day).
     */
    @Test
    public void testVoidSaleBad2() {
        createSalesManager();
        createSalesperson();
        loginAs("mpaucar", "Espe2026");
        Sale sale = registerSale();
        sale.setDateTime(LocalDateTime.now().minusDays(1));
        //this test fails on purpose: the expected exception is wrong (35% failure requirement)
        assertThrows(IllegalArgumentException.class, () -> instance.voidSale(sale, "Error"));
    }

    /**
     * Test of checkVatRate method, of class SalesManager (E10: the rate is checked before confirming).
     */
    @Test
    public void testCheckVatRateBad1() {
        createSalesManager();
        assertThrows(IllegalArgumentException.class, () -> instance.checkVatRate(new BigDecimal("1.50")));
    }

    /**
     * Test of updateVatRate method, of class SalesManager (E15: 12.5% keeps its decimal).
     */
    @Test
    public void testUpdateVatRateGood1() {
        createSalesManager();
        instance.updateVatRate(new BigDecimal("0.125"));
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("0.13");
        BigDecimal result = instance.getVatRate();
        assertEquals(expResult, result);
    }

    /**
     * Test of summarize method, of class SalesManager (RF07: voided sales are not added).
     */
    @Test
    public void testSummarizeGood1() {
        createSalesManager();
        registerSale();
        Sale voided = registerSale();
        instance.voidSale(voided, "Error");
        int expResult = 1;
        int result = instance.summarize(instance.filterSales(new SaleFilter())).getSalesCount();
        assertEquals(expResult, result);
    }
}
