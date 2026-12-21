package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.User;

/**
 * UC-03 Change password and UC-04 Manage user accounts. (RF01)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class UserMenu {

    private static final String NEW_PASSWORD_PROMPT = "Nueva contraseña (mínimo "
            + User.MINIMUM_PASSWORD_LENGTH + " caracteres): ";

    private final InputReader input;
    private final AccessManager accessManager;
    private final ConsoleHelper console;

    public UserMenu(AppContext context, ConsoleHelper console) {
        this.input = context.getInput();
        this.accessManager = context.getAccessManager();
        this.console = console;
    }

    public void changePassword() {
        String current = input.readPassword("Contraseña actual: ");
        String newPassword = input.readPassword(NEW_PASSWORD_PROMPT);
        String confirm = input.readPassword("Confirme la nueva contraseña: ");
        console.save(() -> {
            if (!accessManager.changeOwnPassword(current, newPassword, confirm)) {
                throw new IllegalArgumentException("No se cambió la contraseña: la actual es incorrecta, la nueva "
                        + "tiene menos de " + User.MINIMUM_PASSWORD_LENGTH + " caracteres, es igual a la actual o a "
                        + "una contraseña inicial, o la confirmación no coincide.");
            }
        });
        System.out.println("Contraseña cambiada correctamente.");
    }

    public void manageUsers() {
        while (true) {
            int option = console.showMenu("Gestionar usuarios", "Volver", "Crear usuario", "Actualizar usuario",
                    "Desactivar usuario", "Restablecer contraseña", "Listar usuarios", "Reactivar usuario");
            switch (option) {
                case 1 -> console.runSafely(this::createUser);
                case 2 -> console.runSafely(this::updateUser);
                case 3 -> console.runSafely(this::deactivateUser);
                case 4 -> console.runSafely(this::resetUserPassword);
                case 5 -> listUsers();
                case 6 -> console.runSafely(this::reactivateUser);
                case 0 -> {
                    return;
                }
                default -> console.showInvalidOption();
            }
        }
    }

    private void createUser() {
        String username = input.readText("Nombre de usuario: ");
        String fullName = input.readText("Nombre completo: ");
        Role role = readRole();
        String password = input.readPassword("Contraseña inicial (mínimo " + User.MINIMUM_PASSWORD_LENGTH
                + " caracteres): ");
        console.save(() -> accessManager.createUser(username, fullName, role, password));
        User user = accessManager.findUser(username);
        System.out.println("Usuario creado: " + user.getUsername() + " (id " + user.getId()
                + "). En su primer ingreso debe cambiar la contraseña.");
    }

    private void updateUser() {
        User user = findUser();
        String fullName = input.readTextOrKeep("Nombre completo", user.getFullName());
        boolean changeRole = input.readYesNo("¿Cambiar el rol (actual: " + user.getRole().getLabel() + ")?");
        Role role = changeRole ? readRole() : user.getRole();
        console.save(() -> {
            user.setFullName(fullName);
            user.setRole(role);
            accessManager.updateUser(user);
        });
        System.out.println("Usuario actualizado.");
    }

    private void deactivateUser() {
        User user = findUser();
        if (input.readYesNo("¿Desactivar a " + user.getUsername() + "?")) {
            console.save(() -> accessManager.deactivateUser(user));
            System.out.println("Usuario desactivado.");
        }
    }

    private void reactivateUser() {
        User user = findUser();
        console.save(() -> accessManager.reactivateUser(user));
        System.out.println("Usuario reactivado.");
    }

    private void resetUserPassword() {
        User user = findUser();
        String newPassword = input.readPassword(NEW_PASSWORD_PROMPT);
        console.save(() -> accessManager.resetPassword(user, newPassword));
        System.out.println("Contraseña restablecida. " + user.getUsername() + " debe cambiarla al ingresar.");
    }

    private void listUsers() {
        System.out.printf("%-4s %-14s %-28s %-16s %s%n", "Id", "Usuario", "Nombre", "Rol", "Estado");
        for (User user : accessManager.getUsers()) {
            System.out.printf("%-4d %-14s %-28s %-16s %s%n", user.getId(), user.getUsername(), user.getFullName(),
                    user.getRole().getLabel(), user.isActive() ? "Activo" : "Inactivo");
        }
    }

    private User findUser() {
        return accessManager.findUser(input.readText("Nombre de usuario: "));
    }

    /**
     * The roles are shown with their label in Spanish (NFR-03).
     */
    private Role readRole() {
        String[] labels = new String[accessManager.getRoles().size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = accessManager.getRoles().get(i).getLabel();
        }
        String chosen = input.readOption("Rol:", labels);
        for (Role role : accessManager.getRoles()) {
            if (role.getLabel().equals(chosen)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Rol no válido");
    }
}
