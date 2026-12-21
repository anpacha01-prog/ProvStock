package ec.edu.espe.provstock.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Pachacama Andres, ByteWorks, @ESPE
 */
public class ProfitabilityReportTest {

    private final Role role = new Role(1, Role.SALESPERSON, Arrays.asList(Role.REGISTER_SALE, Role.VOID_SALE));
    private final User maria = new User(1, "vendedor", "Maria Lopez", role, "Vendedor2026");
    private final User pedro = new User(2, "pedro", "Pedro Ramirez", role, "Vendedor2026");
    private final Customer juan = new Customer(2, Customer.CEDULA, "1712345675", "Juan Perez", "", "", "");
    private final Customer andes = new Customer(3, Customer.RUC, "1790011674001", "Instalaciones Andes", "", "", "");
    private final Customer finalConsumer = new Customer(1, Customer.RUC, Customer.FINAL_CONSUMER_ID,
            "CONSUMIDOR FINAL", "", "", "");
    private final Product cable = createProduct();
    private int nextNumber = 1;

    //a cable of 0.80 per meter that costs 0.50, with 1000 meters in stock
    private static Product createProduct() {
        Product product = new Product(1, "CAB-001", new ProductInfo("Cable 12 AWG", Category.CABLES,
                UnitOfMeasure.METER).withPrices(new BigDecimal("0.50"), new BigDecimal("0.80")).withMinimumStock(10));
        product.updateStock(1000);
        return product;
    }

    //a registered sale without VAT of the given meters of cable, made on the given day
    private Sale createSale(User user, Customer customer, double meters, LocalDate day) {
        Sale sale = new Sale(customer, user, BigDecimal.ZERO);
        sale.addProduct(cable, meters);
        sale.calculateTotal();
        sale.setNumber(nextNumber++);
        sale.setDateTime(day.atTime(10, 0));
        return sale;
    }

    private Period november() {
        return new Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
    }

    /**
     * Test of getProfit method, of class ProfitabilityReport (RF03: 10 m x (0.80 - 0.50) = 3.00).
     */
    @Test
    public void testGetProfitGood1() {
        ProfitabilityReport instance = new ProfitabilityReport(november(), Arrays.asList(
                createSale(maria, juan, 10, LocalDate.of(2026, 11, 20))));
        instance.generate();
        BigDecimal expResult = new BigDecimal("3.00");
        BigDecimal result = instance.getProfit(cable);
        assertEquals(expResult, result);
    }

    /**
     * Test of getMargin method, of class ProfitabilityReport (3.00 / 8.00 = 37.50%).
     */
    @Test
    public void testGetMarginGood1() {
        ProfitabilityReport instance = new ProfitabilityReport(november(), Arrays.asList(
                createSale(maria, juan, 10, LocalDate.of(2026, 11, 20))));
        instance.generate();
        BigDecimal expResult = new BigDecimal("37.50");
        BigDecimal result = instance.getMargin(cable);
        assertEquals(expResult, result);
    }

    /**
     * Test of getTotalProfit method, of class ProfitabilityReport (a voided sale gives no profit).
     */
    @Test
    public void testGetTotalProfitStrong1() {
        Sale voided = createSale(maria, juan, 100, LocalDate.of(2026, 11, 20));
        voided.voidSale("Error", maria);
        ProfitabilityReport instance = new ProfitabilityReport(november(), Arrays.asList(voided,
                createSale(maria, juan, 10, LocalDate.of(2026, 11, 20))));
        instance.generate();
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        BigDecimal expResult = new BigDecimal("33.00");
        BigDecimal result = instance.getTotalProfit();
        assertEquals(expResult, result);
    }

    /**
     * Test of getProfit method (Unit 2 inspection, installer, error 3): the profit of a past sale
     * does not change when the purchase cost of the product changes.
     */
    @Test
    public void testGetProfitStrong1() {
        Sale sale = createSale(maria, juan, 10, LocalDate.of(2026, 11, 20));
        cable.averagePurchaseCost(9000, new BigDecimal("0.70"));
        ProfitabilityReport instance = new ProfitabilityReport(november(), Arrays.asList(sale));
        instance.generate();
        assertEquals(new BigDecimal("3.00"), instance.getProfit(cable));
    }
}
