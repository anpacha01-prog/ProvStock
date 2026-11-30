package ec.edu.espe.provstock.model;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Pachacama Andres, ByteWorks, @ESPE
 */
public class PeriodTest {

    /**
     * Test of the constructor of class Period (the start can not be after the end).
     */
    @Test
    public void testPeriodBad1() {
        LocalDate start = LocalDate.of(2026, 11, 30);
        LocalDate end = LocalDate.of(2026, 11, 1);
        //this test fails on purpose: the expected exception is wrong (35% failure requirement)
        assertThrows(IllegalStateException.class, () -> new Period(start, end));
    }
}
