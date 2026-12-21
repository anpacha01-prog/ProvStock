package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.RoleName;
import ec.edu.espe.provstock.model.User;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * Logs in and logs out, checks permissions and manages the accounts (UC-01 to UC-04). (RF01)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class AccessManager {

    //accounts to use the system the first time. Their passwords only work until the first login:
    //the program does not open the main window until the user writes a new one
    public static final String DEFAULT_OWNER_USERNAME = "owner";
    public static final String DEFAULT_OWNER_PASSWORD = "Owner2026";
    public static final String DEFAULT_SALESPERSON_PASSWORD = "Vendedor2026";
    public static final String DEFAULT_WAREHOUSE_CLERK_PASSWORD = "Bodega2026";
    private static final Set<String> INITIAL_PASSWORDS = Set.of(DEFAULT_OWNER_PASSWORD,
            DEFAULT_SALESPERSON_PASSWORD, DEFAULT_WAREHOUSE_CLERK_PASSWORD);

    public static final int MAXIMUM_ATTEMPTS = 3;
    public static final int LOCK_MINUTES = 15;

    private List<User> users;
    private List<Role> roles;
    private User currentUser;
    private IdGenerator idGenerator = IdGenerator.IN_MEMORY;

    public AccessManager() {
        users = new ArrayList<>();
        roles = new ArrayList<>();
        currentUser = null;

        //FR-01.1: the three roles are fixed
        List<String> salespersonPermissions = Arrays.asList(Role.VIEW_PRODUCTS, Role.MANAGE_CUSTOMERS,
                Role.REGISTER_SALE);

        List<String> warehouseClerkPermissions = Arrays.asList(Role.VIEW_PRODUCTS, Role.MANAGE_PRODUCTS,
                Role.VIEW_INVENTORY, Role.ADJUST_STOCK, Role.REGISTER_PURCHASE, Role.RECEIVE_ALERTS);

        //the owner has the permissions of both roles and its own permissions
        List<String> ownerPermissions = Arrays.asList(Role.MANAGE_USERS, Role.MANAGE_CUSTOMERS,
                Role.DEACTIVATE_CUSTOMERS, Role.VIEW_PRODUCTS, Role.MANAGE_PRODUCTS, Role.REGISTER_SALE,
                Role.VOID_SALE, Role.UPDATE_VAT_RATE, Role.ADJUST_STOCK, Role.VIEW_INVENTORY,
                Role.MANAGE_SUPPLIERS, Role.REGISTER_PURCHASE, Role.VIEW_SALES_HISTORY, Role.RECEIVE_ALERTS,
                Role.GENERATE_REPORTS, Role.CREATE_BACKUP);

        roles.add(new Role(1, Role.SALESPERSON, salespersonPermissions));
        roles.add(new Role(2, Role.WAREHOUSE_CLERK, warehouseClerkPermissions));
        roles.add(new Role(3, Role.OWNER, ownerPermissions));

        User owner = new User(1, DEFAULT_OWNER_USERNAME, "Propietario", findRole(Role.OWNER),
                DEFAULT_OWNER_PASSWORD);
        owner.requirePasswordChange();
        users.add(owner);
    }

    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    /**
     * After 3 wrong passwords in a row the account is locked for 15 minutes; the count and the
     * lock are saved with the user, so closing the program does not clear them (NFR-02).
     */
    public boolean login(String username, String password) {
        if (!isRegistered(username)) {
            return false;
        }
        User user = findUser(username);
        if (!user.isActive() || user.isLocked()) {
            return false;
        }
        if (!user.verifyPassword(password)) {
            user.registerFailedAttempt(MAXIMUM_ATTEMPTS, LOCK_MINUTES);
            return false;
        }
        user.clearFailedAttempts();
        user.upgradePasswordHash(password);
        if (INITIAL_PASSWORDS.contains(password)) {
            user.requirePasswordChange();
        }
        currentUser = user;
        return true;
    }

    public boolean isLocked(String username) {
        return isRegistered(username) && findUser(username).isLocked();
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean checkPermission(String permission) {
        return currentUser != null && currentUser.hasPermission(permission);
    }

    public User createUser(String username, String fullName, Role role, String initialPassword) {
        requirePermission(Role.MANAGE_USERS);
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio");
        }
        if (isRegistered(username)) {
            throw new IllegalArgumentException("Ya existe el usuario " + username
                    + (findUser(username).isActive() ? "." : ", pero su cuenta está desactivada: selecciónela en la "
                    + "tabla y use Reactivar."));
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("El nombre completo es obligatorio");
        }
        if (role == null) {
            throw new IllegalArgumentException("El rol es obligatorio");
        }
        //the constructor checks that the password has at least 8 characters (NFR-02)
        User user = new User(0, username.trim(), fullName, role, initialPassword);
        user.setId(idGenerator.next("user", IdGenerator.highest(users, User::getId)));
        //the owner knows this password, so the user must change it in the first login
        user.requirePasswordChange();
        users.add(user);
        return user;
    }

    public void updateUser(User user) {
        requirePermission(Role.MANAGE_USERS);
        if (!users.contains(user)) {
            throw new IllegalArgumentException("El usuario no existe");
        }
        if (user.getFullName() == null || user.getFullName().isBlank() || user.getRole() == null) {
            throw new IllegalArgumentException("El nombre completo y el rol son obligatorios");
        }
    }

    public void deactivateUser(User user) {
        requirePermission(Role.MANAGE_USERS);
        if (user == currentUser) {
            throw new IllegalArgumentException("No puede desactivar su propia cuenta");
        }
        user.deactivate();
    }

    public void reactivateUser(User user) {
        requirePermission(Role.MANAGE_USERS);
        user.activate();
    }

    public void resetPassword(User user, String newPassword) {
        requirePermission(Role.MANAGE_USERS);
        user.resetPassword(newPassword);
        user.clearFailedAttempts();
        if (user != currentUser) {
            user.requirePasswordChange();
        }
    }

    public boolean changeOwnPassword(String current, String newPass, String confirm) {
        if (currentUser == null) {
            return false;
        }
        if (INITIAL_PASSWORDS.contains(newPass) || (newPass != null && newPass.equals(current))) {
            return false;
        }
        return currentUser.changePassword(current, newPass, confirm);
    }

    /**
     * @throws NoSuchElementException if no account has that username
     */
    public User findUser(String username) {
        for (User user : users) {
            if (hasUsername(user, username)) {
                return user;
            }
        }
        throw new NoSuchElementException("No existe el usuario " + username + ".");
    }

    public boolean isRegistered(String username) {
        for (User user : users) {
            if (hasUsername(user, username)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasUsername(User user, String username) {
        return username != null && user.getUsername().equalsIgnoreCase(username.trim());
    }

    /**
     * Replaces the users with the ones read from the data files. If the file had no users,
     * the default owner account is kept so the system can still be used.
     * If somebody is logged in, the session is kept with the same user read from the file.
     * The roles are not read from the files: the three roles and their permissions are
     * fixed in this class (FR-01.1), so editing role.json can not give more permissions.
     */
    public void restoreUsers(List<User> savedUsers) {
        if (savedUsers == null || savedUsers.isEmpty()) {
            return;
        }
        boolean loggedIn = currentUser != null;
        String currentUsername = loggedIn ? currentUser.getUsername() : "";
        users = new ArrayList<>(savedUsers);
        if (loggedIn && isRegistered(currentUsername)) {
            currentUser = findUser(currentUsername);
        }
    }

    /**
     * Updates the users with the ones read again from the database, without changing the objects
     * that the sales, purchases and movements already use.
     */
    public void mergeUsers(List<User> savedUsers) {
        for (User saved : savedUsers) {
            if (isRegistered(saved.getUsername())) {
                findUser(saved.getUsername()).copyFrom(saved);
            } else {
                users.add(saved);
            }
        }
    }

    /**
     * @throws NoSuchElementException if there is no role with that name
     */
    public Role findRole(RoleName name) {
        for (Role role : roles) {
            if (role.getName() == name) {
                return role;
            }
        }
        throw new NoSuchElementException("No existe el rol " + name + ".");
    }

    /**
     * Sensitive operations check the permission again (NFR-02, UI-02). The other control
     * classes also use this method, so the rule is written only once.
     *
     * @throws SecurityException if the logged-in user does not have the permission
     */
    public void requirePermission(String permission) {
        if (!checkPermission(permission)) {
            throw new SecurityException("No tiene permiso para esta operación (" + permission + ")");
        }
    }

    /**
     * @return a read-only list of the users
     */
    public List<User> getUsers() {
        return Collections.unmodifiableList(users);
    }

    /**
     * @return a read-only list of the roles
     */
    public List<Role> getRoles() {
        return Collections.unmodifiableList(roles);
    }
}
