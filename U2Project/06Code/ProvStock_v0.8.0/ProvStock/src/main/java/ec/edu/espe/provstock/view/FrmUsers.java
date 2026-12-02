package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.User;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * UC-03 Manage users: CRUD of User (user.json). The passwords are encrypted: the table
 * shows the start of the SHA-256 hash that is saved, never the password.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmUsers extends JDialog {

    private final AppContext context;
    private final AccessManager accessManager;
    private final List<User> shownUsers = new ArrayList<>();
    private User selectedUser;

    private DefaultTableModel tblUsersModel;
    private JTable tblUsers;
    private JTextField txtUserName;
    private JTextField txtFullName;
    private JComboBox<Role> cmbRole;
    private JPasswordField pwdPassword;
    private JPasswordField pwdConfirm;
    private JLabel lblState;
    private JButton btnSave;
    private JButton btnUpdate;
    private JButton btnDeactivate;
    private JButton btnResetPassword;

    public FrmUsers(Frame owner, AppContext context) {
        super(owner, true);
        this.context = context;
        this.accessManager = context.getAccessManager();
        initComponents();
        loadTable();
        clearForm();
    }

    private void initComponents() {
        setTitle("Gestionar usuarios");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel pnlHeader = SwingSupport.createHeader("Gestión de usuarios",
                "Crear, listar, actualizar, desactivar y restablecer contraseñas (user.json)");

        tblUsersModel = SwingSupport.createTableModel("Id", "Usuario", "Nombre completo", "Rol", "Estado",
                "Hash SHA-256 guardado");
        tblUsers = SwingSupport.createTable(tblUsersModel);
        SwingSupport.setColumnWidths(tblUsers, 30, 80, 140, 80, 55, 290);
        tblUsers.getSelectionModel().addListSelectionListener(evt -> {
            int row = SwingSupport.selectedModelRow(tblUsers);
            if (!evt.getValueIsAdjusting() && row >= 0) {
                showUser(shownUsers.get(row));
            }
        });

        txtUserName = new JTextField(16);
        txtFullName = new JTextField(16);
        cmbRole = new JComboBox<>(accessManager.getRoles().toArray(new Role[0]));
        cmbRole.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                    boolean cellHasFocus) {
                String text = value instanceof Role role ? role.getLabel() : "";
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
        pwdPassword = new JPasswordField(16);
        pwdConfirm = new JPasswordField(16);
        lblState = new JLabel(" ");
        lblState.setFont(SwingSupport.LABEL_FONT);

        JPanel pnlForm = SwingSupport.createSection("Datos del usuario");
        SwingSupport.addRow(pnlForm, 0, "Usuario:", txtUserName);
        SwingSupport.addRow(pnlForm, 1, "Nombre completo:", txtFullName);
        SwingSupport.addRow(pnlForm, 2, "Rol:", cmbRole);
        SwingSupport.addRow(pnlForm, 3, "Contraseña:", pwdPassword);
        SwingSupport.addRow(pnlForm, 4, "Confirmar:", pwdConfirm);
        SwingSupport.addRow(pnlForm, 5, "Estado:", lblState);
        SwingSupport.addFiller(pnlForm, 6);

        JButton btnNew = SwingSupport.createButton("Nuevo");
        btnNew.addActionListener(evt -> clearForm());
        btnSave = SwingSupport.createPrimaryButton("Crear usuario");
        btnSave.addActionListener(evt -> btnSaveActionPerformed());
        btnUpdate = SwingSupport.createButton("Actualizar");
        btnUpdate.addActionListener(evt -> btnUpdateActionPerformed());
        btnDeactivate = SwingSupport.createDangerButton("Desactivar");
        btnDeactivate.addActionListener(evt -> btnDeactivateActionPerformed());
        btnResetPassword = SwingSupport.createButton("Restablecer contraseña");
        btnResetPassword.addActionListener(evt -> btnResetPasswordActionPerformed());

        JPanel pnlButtons = new JPanel(new GridLayout(3, 2, 6, 6));
        pnlButtons.add(btnNew);
        pnlButtons.add(btnSave);
        pnlButtons.add(btnUpdate);
        pnlButtons.add(btnDeactivate);
        pnlButtons.add(btnResetPassword);

        JLabel lblNote = new JLabel("<html><small>Mínimo " + User.MINIMUM_PASSWORD_LENGTH + " caracteres. "
                + "La contraseña se cifra con SHA-256 + salt<br>antes de guardarla en user.json.</small></html>");
        lblNote.setForeground(SwingSupport.SUCCESS);

        JPanel pnlRight = new JPanel(new BorderLayout(0, 8));
        pnlRight.add(pnlForm, BorderLayout.CENTER);
        JPanel pnlRightBottom = new JPanel(new BorderLayout(0, 6));
        pnlRightBottom.add(pnlButtons, BorderLayout.NORTH);
        pnlRightBottom.add(lblNote, BorderLayout.SOUTH);
        pnlRight.add(pnlRightBottom, BorderLayout.SOUTH);

        JPanel pnlBody = new JPanel(new BorderLayout(12, 0));
        pnlBody.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlBody.add(SwingSupport.scroll(tblUsers, 700, 330), BorderLayout.CENTER);
        pnlBody.add(pnlRight, BorderLayout.EAST);

        JButton btnClose = SwingSupport.createButton("Cerrar");
        btnClose.addActionListener(evt -> dispose());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlHeader, BorderLayout.NORTH);
        getContentPane().add(pnlBody, BorderLayout.CENTER);
        getContentPane().add(SwingSupport.createButtonBar(btnClose), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(getOwner());
    }

    private void loadTable() {
        shownUsers.clear();
        shownUsers.addAll(accessManager.getUsers());
        tblUsersModel.setRowCount(0);
        for (User user : shownUsers) {
            tblUsersModel.addRow(new Object[]{user.getId(), user.getUsername(), user.getFullName(),
                user.getRole().getLabel(), user.isActive() ? "Activo" : "Inactivo",
                user.getPasswordHash().substring(0, 24) + "..."});
        }
    }

    private void showUser(User user) {
        selectedUser = user;
        txtUserName.setText(user.getUsername());
        txtUserName.setEditable(false);
        txtFullName.setText(user.getFullName());
        cmbRole.setSelectedItem(user.getRole());
        pwdPassword.setText("");
        pwdConfirm.setText("");
        pwdPassword.setEnabled(false);
        pwdConfirm.setEnabled(false);
        lblState.setText(user.isActive() ? "Activo" : "Inactivo");
        lblState.setForeground(user.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
        btnSave.setEnabled(false);
        btnUpdate.setEnabled(user.isActive());
        btnDeactivate.setEnabled(user.isActive() && user != accessManager.getCurrentUser());
        btnResetPassword.setEnabled(user.isActive());
    }

    private void clearForm() {
        selectedUser = null;
        tblUsers.clearSelection();
        txtUserName.setText("");
        txtUserName.setEditable(true);
        txtFullName.setText("");
        cmbRole.setSelectedIndex(0);
        pwdPassword.setText("");
        pwdConfirm.setText("");
        pwdPassword.setEnabled(true);
        pwdConfirm.setEnabled(true);
        lblState.setText("Nuevo usuario");
        lblState.setForeground(SwingSupport.PRIMARY);
        btnSave.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDeactivate.setEnabled(false);
        btnResetPassword.setEnabled(false);
        txtUserName.requestFocusInWindow();
    }

    private String readNewPassword(JPasswordField password, JPasswordField confirm) {
        char[] first = password.getPassword();
        char[] second = confirm.getPassword();
        if (first.length < User.MINIMUM_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("La contraseña debe tener al menos " + User.MINIMUM_PASSWORD_LENGTH
                    + " caracteres.");
        }
        if (!Arrays.equals(first, second)) {
            throw new IllegalArgumentException("La confirmación no coincide con la contraseña.");
        }
        return new String(first);
    }

    private void btnSaveActionPerformed() {
        User[] created = new User[1];
        boolean done = SwingSupport.runAndSave(this, context, () -> created[0] = accessManager.createUser(
                SwingSupport.required(txtUserName.getText(), "Usuario"),
                SwingSupport.required(txtFullName.getText(), "Nombre completo"),
                SwingSupport.selected(cmbRole), readNewPassword(pwdPassword, pwdConfirm)));
        if (done) {
            SwingSupport.showInfo(this, "Usuario creado: " + created[0].getUsername() + " (id " + created[0].getId()
                    + ").\nSu contraseña quedó guardada como hash SHA-256.");
            loadTable();
            clearForm();
        }
    }

    private void btnUpdateActionPerformed() {
        User user = selectedUser;
        if (user == null) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            user.setFullName(SwingSupport.required(txtFullName.getText(), "Nombre completo"));
            user.setRole(SwingSupport.selected(cmbRole));
            accessManager.updateUser(user);
        });
        if (done) {
            SwingSupport.showInfo(this, "Usuario actualizado.");
        }
        loadTable();
        clearForm();
    }

    private void btnDeactivateActionPerformed() {
        User user = selectedUser;
        if (user == null || !SwingSupport.confirm(this, "¿Desactivar al usuario " + user.getUsername() + "?")) {
            return;
        }
        if (SwingSupport.runAndSave(this, context, () -> accessManager.deactivateUser(user))) {
            SwingSupport.showInfo(this, "Usuario desactivado.");
            loadTable();
            clearForm();
        }
    }

    private void btnResetPasswordActionPerformed() {
        User user = selectedUser;
        if (user == null) {
            return;
        }
        JPasswordField pwdNew = new JPasswordField(16);
        JPasswordField pwdNewConfirm = new JPasswordField(16);
        JPanel pnlPassword = new JPanel(new GridLayout(4, 1, 0, 4));
        pnlPassword.add(new JLabel("Nueva contraseña para " + user.getUsername() + ":"));
        pnlPassword.add(pwdNew);
        pnlPassword.add(new JLabel("Confirme la contraseña:"));
        pnlPassword.add(pwdNewConfirm);
        int answer = JOptionPane.showConfirmDialog(this, pnlPassword, "Restablecer contraseña",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        if (SwingSupport.runAndSave(this, context,
                () -> accessManager.resetPassword(user, readNewPassword(pwdNew, pwdNewConfirm)))) {
            SwingSupport.showInfo(this, "Contraseña restablecida (se generó un nuevo salt y un nuevo hash).");
            loadTable();
            clearForm();
        }
    }
}
