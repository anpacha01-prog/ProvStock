package ec.edu.espe.provstock.model;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class RoleLabelTest {

    /**
     * Test of getLabel method, of class Role.
     */
    @Test
    public void testGetLabelGood1() {
        Role instance = new Role(3, Role.OWNER, new ArrayList<>());
        String expResult = "Propietario";
        String result = instance.getLabel();
        assertEquals(expResult, result);
    }

    /**
     * Test of getLabel method, of class Role: the role is Labeled, so the windows show its label.
     */
    @Test
    public void testGetLabelGood2() {
        Labeled instance = new Role(1, Role.SALESPERSON, new ArrayList<>());
        String expResult = "Vendedor";
        String result = instance.getLabel();
        assertEquals(expResult, result);
    }

    /**
     * Test of getLabel method, of class Role.
     */
    @Test
    public void testGetLabelBad1() {
        Role instance = new Role(2, Role.WAREHOUSE_CLERK, new ArrayList<>());
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        String expResult = "WAREHOUSE_CLERK";
        String result = instance.getLabel();
        assertEquals(expResult, result);
    }
}
