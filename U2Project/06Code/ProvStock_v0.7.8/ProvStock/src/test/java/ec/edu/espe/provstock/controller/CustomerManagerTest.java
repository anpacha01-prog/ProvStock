package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.Role;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Paucar Matias, ByteWorks, @ESPE
 */
public class CustomerManagerTest {

    //P4 (D6): the control classes check permissions, so the tests log in as the owner
    private static AccessManager ownerSession() {
        AccessManager accessManager = new AccessManager();
        accessManager.login("owner", "Owner2026");
        return accessManager;
    }

    /**
     * Test of getFinalConsumer method, of class CustomerManager.
     */
    @Test
    public void testGetFinalConsumerGood1() {
        CustomerManager instance = new CustomerManager(ownerSession());
        String expResult = Customer.FINAL_CONSUMER_ID;
        String result = instance.getFinalConsumer().getIdentificationNumber();
        assertEquals(expResult, result);
    }

    /**
     * Test of registerCustomer method, of class CustomerManager.
     */
    @Test
    public void testRegisterCustomerGood1() {
        CustomerManager instance = new CustomerManager(ownerSession());
        Customer customer = new Customer(0, Customer.CEDULA, "1710034065", "Matias Paucar", "0991234567", "matias@espe.edu.ec", "Sangolqui");
        instance.registerCustomer(customer);
        boolean expResult = true;
        boolean result = instance.isRegistered("1710034065");
        assertEquals(expResult, result);
    }

    /**
     * Test of registerCustomer method, of class CustomerManager.
     */
    @Test
    public void testRegisterCustomerBad1() {
        CustomerManager instance = new CustomerManager(ownerSession());
        Customer customer = new Customer(0, Customer.CEDULA, "1710034065", "Matias Paucar", "0991234567", "matias@espe.edu.ec", "Sangolqui");
        instance.registerCustomer(customer);
        Customer repeated = new Customer(0, Customer.CEDULA, "1710034065", "Otro Cliente", "", "", "");
        //this test fails on purpose: the expected exception is wrong (35% failure requirement)
        assertThrows(IllegalStateException.class, () -> instance.registerCustomer(repeated));
    }

    /**
     * Test of searchByName method, of class CustomerManager.
     */
    @Test
    public void testSearchByNameGood1() {
        CustomerManager instance = new CustomerManager(ownerSession());
        Customer customer = new Customer(0, Customer.CEDULA, "1710034065", "Matias Paucar", "0991234567", "matias@espe.edu.ec", "Sangolqui");
        instance.registerCustomer(customer);
        int expResult = 1;
        int result = instance.searchByName("paucar").size();
        assertEquals(expResult, result);
    }

    //P10: the owner creates a salesperson and the session changes to that salesperson
    private static AccessManager salespersonSession() {
        AccessManager accessManager = ownerSession();
        accessManager.createUser("mpaucar", "Matias Paucar", accessManager.findRole(Role.SALESPERSON), "Espe2026");
        accessManager.logout();
        accessManager.login("mpaucar", "Espe2026");
        return accessManager;
    }

    /**
     * Test of deactivateCustomer method, of class CustomerManager (D6: only the owner deactivates customers).
     */
    @Test
    public void testDeactivateCustomerBad1() {
        CustomerManager instance = new CustomerManager(salespersonSession());
        Customer customer = new Customer(0, Customer.CEDULA, "1710034065", "Matias Paucar", "0991234567", "", "");
        instance.registerCustomer(customer);
        assertThrows(SecurityException.class, () -> instance.deactivateCustomer(customer));
    }

    /**
     * Test of registerCustomer method, of class CustomerManager (the salesperson can register customers).
     */
    @Test
    public void testRegisterCustomerGood2() {
        CustomerManager instance = new CustomerManager(salespersonSession());
        instance.registerCustomer(new Customer(0, Customer.CEDULA, "1712345675", "Juan Perez", "", "", ""));
        boolean expResult = true;
        boolean result = instance.isRegistered("1712345675");
        assertEquals(expResult, result);
    }

    /**
     * Test of registerCustomer method, of class CustomerManager (CC-01: the message says which data is wrong).
     */
    @Test
    public void testRegisterCustomerBad2() {
        CustomerManager instance = new CustomerManager(ownerSession());
        Customer customer = new Customer(0, Customer.CEDULA, "1710034065", "Matias Paucar", "123", "", "");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> instance.registerCustomer(customer));
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        String expResult = "El correo no es válido";
        String result = error.getMessage();
        assertEquals(expResult, result);
    }
}
