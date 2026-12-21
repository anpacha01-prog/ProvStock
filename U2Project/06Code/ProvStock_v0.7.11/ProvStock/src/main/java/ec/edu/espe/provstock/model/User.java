package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.PasswordHasher;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

/**
 * A person with an account in the system (Table B6). (RF01)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class User {

    public static final int MINIMUM_PASSWORD_LENGTH = 8;

    private int id;
    private String username;
    private String fullName;
    private String passwordHash;
    private String salt;
    private Role role;
    private boolean active;
    //true while the user has an initial password that somebody else knows
    private boolean passwordChangeRequired;
    //saved with the user, so closing the program does not clear them
    private int failedAttempts;
    private LocalDateTime lockedUntil;

    public User(int id, String username, String fullName, Role role, String initialPassword) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.active = true;
        resetPassword(initialPassword);
    }

    /**
     * Restores a user read from the data files. The password is NOT hashed again:
     * the saved hash and salt are kept as they are. Only FileManager uses it.
     */
    public User(int id, String username, String fullName, Role role, String passwordHash, String salt,
            boolean active) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.active = active;
    }

    /**
     * Restores the security data read from the data files. Only FileManager uses it.
     */
    public void restoreSecurity(boolean passwordChangeRequired, int failedAttempts, LocalDateTime lockedUntil) {
        this.passwordChangeRequired = passwordChangeRequired;
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
    }

    /**
     * Takes the data of the same user read again from the database. The object stays the same,
     * because the sales, purchases and movements point to it.
     */
    public void copyFrom(User saved) {
        this.fullName = saved.fullName;
        this.role = saved.role;
        this.passwordHash = saved.passwordHash;
        this.salt = saved.salt;
        this.active = saved.active;
        restoreSecurity(saved.passwordChangeRequired, saved.failedAttempts, saved.lockedUntil);
    }

    public boolean verifyPassword(String plainPassword) {
        return PasswordHasher.matches(plainPassword, salt, passwordHash);
    }

    /**
     * Counts a wrong password. With the maximum number of attempts the account is locked for
     * some minutes; a lock that already ended starts the count again.
     */
    public void registerFailedAttempt(int maximumAttempts, int lockMinutes) {
        if (lockedUntil != null && !isLocked()) {
            clearFailedAttempts();
        }
        failedAttempts++;
        if (failedAttempts >= maximumAttempts) {
            lockedUntil = LocalDateTime.now().plusMinutes(lockMinutes);
        }
    }

    public void clearFailedAttempts() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    public boolean isLocked() {
        return lockedUntil != null && LocalDateTime.now().isBefore(lockedUntil);
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    /**
     * The next time that the user logs in, he or she must write a new password.
     */
    public void requirePasswordChange() {
        this.passwordChangeRequired = true;
    }

    /**
     * Saves the same password again with the current hash method (PBKDF2). Only AccessManager
     * uses it, when the user logs in with a hash of an old version.
     */
    public void upgradePasswordHash(String verifiedPassword) {
        if (PasswordHasher.isOutdated(passwordHash)) {
            this.salt = generateSalt();
            this.passwordHash = PasswordHasher.hash(verifiedPassword, salt);
        }
    }

    public boolean changePassword(String current, String newPass, String confirm) {
        if (!verifyPassword(current)) {
            return false;
        }
        if (newPass == null || newPass.length() < MINIMUM_PASSWORD_LENGTH) {
            return false;
        }
        if (!newPass.equals(confirm)) {
            return false;
        }
        resetPassword(newPass);
        passwordChangeRequired = false;
        return true;
    }

    public void resetPassword(String newPassword) {
        //NFR-02: the password must have at least 8 characters
        if (newPassword == null || newPassword.length() < MINIMUM_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("La contraseña debe tener al menos "
                    + MINIMUM_PASSWORD_LENGTH + " caracteres");
        }
        this.salt = generateSalt();
        this.passwordHash = PasswordHasher.hash(newPassword, salt);
    }

    public boolean hasPermission(String permission) {
        return active && role != null && role.hasPermission(permission);
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public boolean isActive() {
        return active;
    }

    private static String generateSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Override
    public String toString() {
        return "User{" + "id=" + id + ", username=" + username + ", fullName=" + fullName
                + ", role=" + (role == null ? null : role.getName()) + ", active=" + active + '}';
    }

    /**
     * @return the id
     */
    public int getId() {
        return id;
    }

    /**
     * @param id the id to set
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * @return the username
     */
    public String getUsername() {
        return username;
    }

    /**
     * @return the fullName
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * @param fullName the fullName to set
     */
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    /**
     * @return the passwordHash (needed to save the user in a file)
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * @return the salt (needed to save the user in a file)
     */
    public String getSalt() {
        return salt;
    }

    /**
     * @return the role
     */
    public Role getRole() {
        return role;
    }

    /**
     * @param role the role to set
     */
    public void setRole(Role role) {
        this.role = role;
    }
}
