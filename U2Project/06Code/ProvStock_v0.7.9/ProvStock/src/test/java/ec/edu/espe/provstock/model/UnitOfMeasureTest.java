package ec.edu.espe.provstock.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Parra Carlos, ByteWorks, @ESPE
 */
public class UnitOfMeasureTest {

    /**
     * Test of allowsDecimals method, of class UnitOfMeasure (D5).
     */
    @Test
    public void testAllowsDecimalsGood1() {
        boolean expResult = true;
        boolean result = UnitOfMeasure.METER.allowsDecimals();
        assertEquals(expResult, result);
    }

    /**
     * Test of isValidQuantity method, of class UnitOfMeasure (D5: 2.5 boxes are not valid).
     */
    @Test
    public void testIsValidQuantityBad1() {
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        boolean expResult = true;
        boolean result = UnitOfMeasure.BOX.isValidQuantity(2.5);
        assertEquals(expResult, result);
    }
}
