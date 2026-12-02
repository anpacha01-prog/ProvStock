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
public class SalesBySalespersonReportTest {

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
     * Test of getSummary method, of class SalesBySalespersonReport (RF01: sales of each user).
     */
    @Test
    public void testGetSummaryGood1() {
        SalesBySalespersonReport instance = new SalesBySalespersonReport(november(), Arrays.asList(
                createSale(maria, juan, 10, LocalDate.of(2026, 11, 20)), createSale(maria, andes, 5, LocalDate.of(2026, 11, 20)), createSale(pedro, juan, 1, LocalDate.of(2026, 11, 20))));
        instance.generate();
        int expResult = 2;
        int result = instance.getSummary(maria).getSalesCount();
        assertEquals(expResult, result);
        assertEquals(maria, instance.getSalespeople().get(0));
    }

    /**
     * Test of getSummary method, of class SalesBySalespersonReport (RF01: the voided sales are counted apart).
     */
    @Test
    public void testGetSummaryStrong1() {
        Sale voided = createSale(maria, juan, 10, LocalDate.of(2026, 11, 20));
        voided.voidSale("Error", maria);
        SalesBySalespersonReport instance = new SalesBySalespersonReport(november(), Arrays.asList(voided,
                createSale(maria, juan, 5, LocalDate.of(2026, 11, 20))));
        instance.generate();
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        int expResult = 0;
        int result = instance.getSummary(maria).getVoidedCount();
        assertEquals(expResult, result);
    }
}
