package ec.edu.espe.provstock.utils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Tests of PasswordHasher (Unit 2 inspection, item 7: weak hash of the passwords).
 *
 * @author Pachacama Andres, ByteWorks, @ESPE
 */
public class PasswordHasherTest {

    /**
     * Test of matches method: the right password.
     */
    @Test
    public void testMatchesGood1() {
        String savedHash = PasswordHasher.hash("Espe2026", "salt");
        assertTrue(PasswordHasher.matches("Espe2026", "salt", savedHash));
    }

    /**
     * Test of matches method: another password, another salt and no password.
     */
    @Test
    public void testMatchesBad1() {
        String savedHash = PasswordHasher.hash("Espe2026", "salt");
        assertFalse(PasswordHasher.matches("espe2026", "salt", savedHash));
        assertFalse(PasswordHasher.matches("Espe2026", "pepper", savedHash));
        assertFalse(PasswordHasher.matches(null, "salt", savedHash));
    }

    /**
     * Test of matches method: a hash of version 0.7.7 (SHA-256 of salt + password) still works,
     * and it is marked as outdated.
     */
    @Test
    public void testMatchesStrong1() {
        String sha256 = "c70f4fde779a05985c805f9e1e6413c196925fe3b5272f4f658dfbbfd1d9f93b";
        assertTrue(PasswordHasher.matches("Espe2026", "salt", sha256));
        assertTrue(PasswordHasher.isOutdated(sha256));
    }

    /**
     * Test of hash method: the same password with another salt gives another hash.
     */
    @Test
    public void testHashStrong1() {
        String savedHash = PasswordHasher.hash("Espe2026", "salt");
        assertNotEquals(savedHash, PasswordHasher.hash("Espe2026", "pepper"));
        assertFalse(PasswordHasher.isOutdated(savedHash));
    }
}
