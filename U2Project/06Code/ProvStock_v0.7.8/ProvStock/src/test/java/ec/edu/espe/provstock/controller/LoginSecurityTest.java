package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.User;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Tests of the lock and the initial passwords of AccessManager (Unit 2 inspection, item 7).
 *
 * @author Pachacama Andres, ByteWorks, @ESPE
 */
public class LoginSecurityTest {

    private AccessManager createManagerWithSalesperson() {
        AccessManager instance = new AccessManager();
        instance.login("owner", AccessManager.DEFAULT_OWNER_PASSWORD);
        instance.createUser("mpaucar", "Matias Paucar", instance.findRole(Role.SALESPERSON), "Temporal1");
        instance.logout();
        return instance;
    }

    /**
     * Test of login method: after 3 wrong passwords not even the right one works.
     */
    @Test
    public void testLoginBad1() {
        AccessManager instance = createManagerWithSalesperson();
        for (int i = 0; i < AccessManager.MAXIMUM_ATTEMPTS; i++) {
            assertFalse(instance.login("mpaucar", "incorrecta"));
        }
        assertTrue(instance.isLocked("mpaucar"));
        assertFalse(instance.login("mpaucar", "Temporal1"));
    }

    /**
     * Test of login method: a right password starts the count again.
     */
    @Test
    public void testLoginGood1() {
        AccessManager instance = createManagerWithSalesperson();
        instance.login("mpaucar", "incorrecta");
        instance.login("mpaucar", "incorrecta");
        assertTrue(instance.login("mpaucar", "Temporal1"));
        assertEquals(0, instance.getCurrentUser().getFailedAttempts());
    }

    /**
     * Test of login method: a lock that already ended does not count.
     */
    @Test
    public void testLoginStrong1() {
        AccessManager instance = createManagerWithSalesperson();
        instance.findUser("mpaucar").restoreSecurity(false, 3, LocalDateTime.now().minusMinutes(1));
        assertFalse(instance.login("mpaucar", "incorrecta"));
        assertFalse(instance.isLocked("mpaucar"));
        assertTrue(instance.login("mpaucar", "Temporal1"));
    }

    /**
     * Test of resetPassword method: the owner unlocks the account and the user must change the
     * password.
     */
    @Test
    public void testResetPasswordGood1() {
        AccessManager instance = createManagerWithSalesperson();
        User user = instance.findUser("mpaucar");
        user.restoreSecurity(false, 3, LocalDateTime.now().plusMinutes(10));
        instance.login("owner", AccessManager.DEFAULT_OWNER_PASSWORD);
        instance.resetPassword(user, "Temporal2");
        assertTrue(instance.login("mpaucar", "Temporal2"));
        assertTrue(user.isPasswordChangeRequired());
    }

    /**
     * Test of changeOwnPassword method: an initial password can not be used again.
     */
    @Test
    public void testChangeOwnPasswordStrong1() {
        AccessManager instance = new AccessManager();
        String initial = AccessManager.DEFAULT_OWNER_PASSWORD;
        instance.login("owner", initial);
        assertTrue(instance.getCurrentUser().isPasswordChangeRequired());
        assertFalse(instance.changeOwnPassword(initial, initial, initial));
        assertTrue(instance.changeOwnPassword(initial, "MiClave2027", "MiClave2027"));
        assertFalse(instance.getCurrentUser().isPasswordChangeRequired());
    }
}
