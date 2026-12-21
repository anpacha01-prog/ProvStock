package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.User;
import java.awt.Color;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Manage users (RF01), as a JFrame Form. Only the owner opens it (permission MANAGE_USERS).
 * Create (Guardar nuevo), Read all (the table), Update (name and role), Restablecer contraseña,
 * and Delete (Desactivar: the account stays with active = false, so its sales keep the user).
 * AccessManager checks the rules: the username can not be repeated, the password has at least 8
 * characters and nobody can deactivate his or her own account.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmUsers extends javax.swing.JFrame {

    private final AppContext context;
    private final AccessManager accessManager;
    private final List<User> shownUsers = new ArrayList<>();
    private User selectedUser;

    /**
     * Creates new form FrmUsers
     */
    public FrmUsers(AppContext context) {
        this.context = context;
        this.accessManager = context.getAccessManager();
        accessManager.requirePermission(Role.MANAGE_USERS);
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        getContentPane().setBackground(SwingSupport.BACKGROUND);
        prepareComponents();
        loadTable();
        clearForm();
        context.onRestore(this, this::showCurrentData);
    }

    /**
     * After a change that could not be saved: the table shows the current data and the form
     * keeps what the user typed.
     */
    private void showCurrentData() {
        String username = selectedUser == null ? null : selectedUser.getUsername();
        loadTable();
        selectedUser = username != null && accessManager.isRegistered(username) ? accessManager.findUser(username) : null;
    }

    private void prepareComponents() {
        SwingSupport.fillCombo(cmbRole, accessManager.getRoles().toArray(new Role[0]), null);
        lblPasswordHint.setText("<html>Solo para crear el usuario o restablecer su contraseña (mínimo "
                + User.MINIMUM_PASSWORD_LENGTH + " caracteres). \"Actualizar\" no la cambia.</html>");
        tblUsers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblUsers.setRowHeight(24);
        tblUsers.setFillsViewportHeight(true);
        tblUsers.getTableHeader().setReorderingAllowed(false);
        tblUsers.setDefaultRenderer(Object.class, new UserRenderer());
        SwingSupport.setColumnWidths(tblUsers, 120, 230, 150, 90);
        tblUsers.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                int row = SwingSupport.selectedModelRow(tblUsers);
                if (row >= 0) {
                    showUser(shownUsers.get(row));
                }
            }
        });
    }

    private void loadTable() {
        SwingSupport.clearSelection(tblUsers);
        shownUsers.clear();
        shownUsers.addAll(accessManager.getUsers());
        DefaultTableModel model = (DefaultTableModel) tblUsers.getModel();
        model.setRowCount(0);
        for (User user : shownUsers) {
            model.addRow(new Object[]{user.getUsername(), user.getFullName(), user.getRole().getLabel(),
                user.isActive() ? "Activo" : "Inactivo"});
        }
    }

    private void showUser(User user) {
        selectedUser = user;
        txtUserName.setText(user.getUsername());
        txtUserName.setEditable(false);
        txtFullName.setText(user.getFullName());
        cmbRole.setSelectedItem(user.getRole());
        pwdPassword.setText("");
        pwdConfirmPassword.setText("");
        boolean itself = user == accessManager.getCurrentUser();
        lblState.setText((user.isActive() ? "Activo" : "Inactivo") + (itself ? "  (su cuenta)" : ""));
        lblState.setForeground(user.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
        btnSave.setEnabled(false);
        btnUpdate.setEnabled(user.isActive());
        btnResetPassword.setEnabled(user.isActive());
        btnDeactivate.setEnabled(user.isActive() && !itself);
        btnReactivate.setEnabled(!user.isActive());
    }

    private void clearForm() {
        selectedUser = null;
        tblUsers.clearSelection();
        txtUserName.setText("");
        txtUserName.setEditable(true);
        txtFullName.setText("");
        pwdPassword.setText("");
        pwdConfirmPassword.setText("");
        cmbRole.setSelectedIndex(0);
        lblState.setText("Nuevo usuario");
        lblState.setForeground(SwingSupport.INK);
        btnSave.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnResetPassword.setEnabled(false);
        btnDeactivate.setEnabled(false);
        btnReactivate.setEnabled(false);
        txtUserName.requestFocusInWindow();
    }

    // =====================================================================
    // Create, update, reset password, deactivate
    // =====================================================================
    private void saveNewUser() {
        User[] created = new User[1];
        boolean done = SwingSupport.runAndSave(this, context, () -> created[0] = accessManager.createUser(
                SwingSupport.required(txtUserName.getText(), "Usuario"),
                SwingSupport.required(txtFullName.getText(), "Nombre completo"), SwingSupport.selected(cmbRole),
                readConfirmedPassword()));
        if (done) {
            SwingSupport.showInfo(this, "Usuario " + created[0].getUsername() + " creado con el rol "
                    + created[0].getRole().getLabel() + ".\nEn su primer ingreso debe cambiar la contraseña.");
            loadTable();
            clearForm();
        }
    }

    /**
     * The password is written twice, so a typing error does not leave the user without access.
     */
    private String readConfirmedPassword() {
        String password = new String(pwdPassword.getPassword());
        if (password.length() < User.MINIMUM_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("La contraseña debe tener al menos " + User.MINIMUM_PASSWORD_LENGTH
                    + " caracteres.");
        }
        if (!password.equals(new String(pwdConfirmPassword.getPassword()))) {
            throw new IllegalArgumentException("La confirmación no coincide con la contraseña.");
        }
        return password;
    }

    private void updateUser() {
        if (selectedUser == null) {
            SwingSupport.showError(this, "Seleccione un usuario de la tabla.");
            return;
        }
        User user = selectedUser;
        if (pwdPassword.getPassword().length > 0 && !SwingSupport.confirm(this, "\"Actualizar\" solo guarda el nombre "
                + "y el rol: la contraseña que escribió NO se va a cambiar.\nPara cambiarla use \"Restablecer "
                + "contraseña\". ¿Actualizar solo el nombre y el rol?")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> {
            String fullName = SwingSupport.required(txtFullName.getText(), "Nombre completo");
            Role role = SwingSupport.selected(cmbRole);
            //the owner can not take away his or her own permissions by mistake
            if (user == accessManager.getCurrentUser() && role != user.getRole()) {
                throw new IllegalArgumentException("No puede cambiar el rol de su propia cuenta.");
            }
            user.setFullName(fullName);
            user.setRole(role);
            accessManager.updateUser(user);
        });
        if (done) {
            SwingSupport.showInfo(this, "Usuario actualizado.");
            loadTable();
            clearForm();
        }
    }

    private void resetPassword() {
        if (selectedUser == null) {
            SwingSupport.showError(this, "Seleccione un usuario de la tabla.");
            return;
        }
        User user = selectedUser;
        String[] password = new String[1];
        if (!SwingSupport.runSafely(this, () -> password[0] = readConfirmedPassword())) {
            return;
        }
        if (!SwingSupport.confirm(this, "¿Restablecer la contraseña de " + user.getUsername()
                + " con la que escribió en \"Contraseña\"?")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> accessManager.resetPassword(user, password[0]));
        if (done) {
            SwingSupport.showInfo(this, "Contraseña restablecida. Entréguela a " + user.getFullName()
                    + "; el programa le pedirá cambiarla cuando ingrese.");
            clearForm();
        }
    }

    private void deactivateUser() {
        if (selectedUser == null) {
            SwingSupport.showError(this, "Seleccione un usuario de la tabla.");
            return;
        }
        User user = selectedUser;
        if (!SwingSupport.confirm(this, "¿Desactivar la cuenta " + user.getUsername()
                + "?\nYa no podrá iniciar sesión; sus ventas anteriores se conservan.")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> accessManager.deactivateUser(user));
        if (done) {
            SwingSupport.showInfo(this, "Cuenta desactivada.");
            loadTable();
            clearForm();
        }
    }

    private void reactivateUser() {
        if (selectedUser == null) {
            SwingSupport.showError(this, "Seleccione un usuario de la tabla.");
            return;
        }
        User user = selectedUser;
        if (!SwingSupport.confirm(this, "¿Reactivar la cuenta " + user.getUsername() + "?\nPodrá iniciar sesión otra vez.")) {
            return;
        }
        boolean done = SwingSupport.runAndSave(this, context, () -> accessManager.reactivateUser(user));
        if (done) {
            SwingSupport.showInfo(this, "Cuenta reactivada.");
            loadTable();
            clearForm();
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlHeader = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        pnlAccent = new javax.swing.JPanel();
        scrUsers = new javax.swing.JScrollPane();
        tblUsers = new javax.swing.JTable();
        lblLegend = new javax.swing.JLabel();
        lblUserData = new javax.swing.JLabel();
        lblUserName = new javax.swing.JLabel();
        txtUserName = new javax.swing.JTextField();
        lblFullName = new javax.swing.JLabel();
        txtFullName = new javax.swing.JTextField();
        lblRole = new javax.swing.JLabel();
        cmbRole = new javax.swing.JComboBox<>();
        lblPassword = new javax.swing.JLabel();
        pwdPassword = new javax.swing.JPasswordField();
        lblStateTitle = new javax.swing.JLabel();
        lblState = new javax.swing.JLabel();
        lblPasswordHint = new javax.swing.JLabel();
        btnNew = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();
        btnUpdate = new javax.swing.JButton();
        btnResetPassword = new javax.swing.JButton();
        btnDeactivate = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        lblConfirmPassword = new javax.swing.JLabel();
        pwdConfirmPassword = new javax.swing.JPasswordField();
        btnReactivate = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gestionar usuarios");

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Gestión de usuarios");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setText("Crear usuarios, cambiar su rol, restablecer contraseñas, desactivar y reactivar cuentas (RF01)");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1008, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 1008, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
        );
        pnlHeaderLayout.setVerticalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(6, 6, 6)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 28, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(36, 36, 36)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 8, Short.MAX_VALUE))
        );

        pnlAccent.setBackground(new java.awt.Color(234, 88, 12));

        javax.swing.GroupLayout pnlAccentLayout = new javax.swing.GroupLayout(pnlAccent);
        pnlAccent.setLayout(pnlAccentLayout);
        pnlAccentLayout.setHorizontalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1040, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 4, Short.MAX_VALUE)
        );

        tblUsers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Usuario", "Nombre completo", "Rol", "Estado"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });

        scrUsers.setViewportView(tblUsers);

        lblLegend.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblLegend.setForeground(new java.awt.Color(82, 82, 82));
        lblLegend.setText("En gris: cuentas desactivadas; se pueden reactivar. No puede desactivar su propia cuenta.");

        lblUserData.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblUserData.setForeground(new java.awt.Color(17, 17, 17));
        lblUserData.setText("Datos del usuario");

        lblUserName.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblUserName.setText("Usuario:");

        txtUserName.setFont(new java.awt.Font("JetBrains Mono", 0, 13)); // NOI18N
        txtUserName.setText("");

        lblFullName.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblFullName.setText("Nombre completo:");

        txtFullName.setText("");

        lblRole.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblRole.setText("Rol:");


        lblPassword.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblPassword.setText("Contraseña:");

        pwdPassword.setText("");

        lblStateTitle.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblStateTitle.setText("Estado:");

        lblState.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblState.setForeground(new java.awt.Color(17, 17, 17));
        lblState.setText("Nuevo usuario");

        lblPasswordHint.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblPasswordHint.setForeground(new java.awt.Color(82, 82, 82));
        lblPasswordHint.setText("");

        btnNew.setText("Nuevo");
        btnNew.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(234, 88, 12));
        btnSave.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Guardar nuevo");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
            }
        });

        btnUpdate.setText("Actualizar");
        btnUpdate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateActionPerformed(evt);
            }
        });

        btnResetPassword.setText("Restablecer contraseña");
        btnResetPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnResetPasswordActionPerformed(evt);
            }
        });

        btnDeactivate.setBackground(new java.awt.Color(185, 28, 28));
        btnDeactivate.setForeground(new java.awt.Color(255, 255, 255));
        btnDeactivate.setText("Desactivar");
        btnDeactivate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeactivateActionPerformed(evt);
            }
        });

        btnClose.setText("Atrás");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        lblConfirmPassword.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblConfirmPassword.setText("Confirmar:");

        pwdConfirmPassword.setText("");

        btnReactivate.setBackground(new java.awt.Color(21, 128, 61));
        btnReactivate.setForeground(new java.awt.Color(255, 255, 255));
        btnReactivate.setText("Reactivar");
        btnReactivate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReactivateActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 1040, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 1040, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrUsers, javax.swing.GroupLayout.PREFERRED_SIZE, 600, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 428, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblLegend, javax.swing.GroupLayout.PREFERRED_SIZE, 600, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 428, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(lblUserData, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 110, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(lblUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 284, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(760, 760, 760)
                .addComponent(txtUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 268, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(lblFullName, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 284, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(760, 760, 760)
                .addComponent(txtFullName, javax.swing.GroupLayout.PREFERRED_SIZE, 268, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(lblRole, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 284, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(760, 760, 760)
                .addComponent(cmbRole, javax.swing.GroupLayout.PREFERRED_SIZE, 268, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(lblPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 284, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(760, 760, 760)
                .addComponent(pwdPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 268, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(lblStateTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 284, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(760, 760, 760)
                .addComponent(lblState, javax.swing.GroupLayout.PREFERRED_SIZE, 268, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(lblPasswordHint, javax.swing.GroupLayout.PREFERRED_SIZE, 398, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(btnNew, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 215, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(833, 833, 833)
                .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 215, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(833, 833, 833)
                .addComponent(btnResetPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(btnDeactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 215, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(938, 938, 938)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(630, 630, 630)
                .addComponent(lblConfirmPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 284, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(760, 760, 760)
                .addComponent(pwdConfirmPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 268, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(833, 833, 833)
                .addComponent(btnReactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 195, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 496, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(64, 64, 64)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 492, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(84, 84, 84)
                .addComponent(scrUsers, javax.swing.GroupLayout.PREFERRED_SIZE, 416, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 60, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(506, 506, 506)
                .addComponent(lblLegend, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 34, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(84, 84, 84)
                .addComponent(lblUserData, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 450, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(118, 118, 118)
                .addComponent(lblUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 416, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(118, 118, 118)
                .addComponent(txtUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 416, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(154, 154, 154)
                .addComponent(lblFullName, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 380, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(154, 154, 154)
                .addComponent(txtFullName, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 380, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(190, 190, 190)
                .addComponent(lblRole, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 344, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(190, 190, 190)
                .addComponent(cmbRole, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 344, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(226, 226, 226)
                .addComponent(lblPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 308, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(226, 226, 226)
                .addComponent(pwdPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 308, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(298, 298, 298)
                .addComponent(lblStateTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 236, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(298, 298, 298)
                .addComponent(lblState, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 236, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(330, 330, 330)
                .addComponent(lblPasswordHint, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 194, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(376, 376, 376)
                .addComponent(btnNew, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 154, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(376, 376, 376)
                .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 154, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(412, 412, 412)
                .addComponent(btnUpdate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 118, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(412, 412, 412)
                .addComponent(btnResetPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 118, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(448, 448, 448)
                .addComponent(btnDeactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 82, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(516, 516, 516)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 16, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(262, 262, 262)
                .addComponent(lblConfirmPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 272, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(262, 262, 262)
                .addComponent(pwdConfirmPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 272, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(448, 448, 448)
                .addComponent(btnReactivate, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 82, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnNewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewActionPerformed
        clearForm();
    }//GEN-LAST:event_btnNewActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        saveNewUser();
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateActionPerformed
        updateUser();
    }//GEN-LAST:event_btnUpdateActionPerformed

    private void btnResetPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetPasswordActionPerformed
        resetPassword();
    }//GEN-LAST:event_btnResetPasswordActionPerformed

    private void btnDeactivateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeactivateActionPerformed
        deactivateUser();
    }//GEN-LAST:event_btnDeactivateActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnReactivateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReactivateActionPerformed
        reactivateUser();
    }//GEN-LAST:event_btnReactivateActionPerformed

    /**
     * Usernames in JetBrains Mono; the deactivated accounts in gray.
     */
    private class UserRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            int modelColumn = table.convertColumnIndexToModel(column);
            component.setFont(modelColumn == 0 ? SwingSupport.MONOSPACED_FONT : table.getFont());
            User user = shownUsers.get(table.convertRowIndexToModel(row));
            if (!isSelected) {
                component.setBackground(Color.WHITE);
                component.setForeground(user.isActive() ? SwingSupport.INK : SwingSupport.LINE);
                if (modelColumn == 3) {
                    component.setForeground(user.isActive() ? SwingSupport.SUCCESS : SwingSupport.DANGER);
                }
            }
            return component;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnDeactivate;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnReactivate;
    private javax.swing.JButton btnResetPassword;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnUpdate;
    private javax.swing.JComboBox<ec.edu.espe.provstock.model.Role> cmbRole;
    private javax.swing.JLabel lblConfirmPassword;
    private javax.swing.JLabel lblFullName;
    private javax.swing.JLabel lblLegend;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblPasswordHint;
    private javax.swing.JLabel lblRole;
    private javax.swing.JLabel lblState;
    private javax.swing.JLabel lblStateTitle;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUserData;
    private javax.swing.JLabel lblUserName;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPasswordField pwdConfirmPassword;
    private javax.swing.JPasswordField pwdPassword;
    private javax.swing.JScrollPane scrUsers;
    private javax.swing.JTable tblUsers;
    private javax.swing.JTextField txtFullName;
    private javax.swing.JTextField txtUserName;
    // End of variables declaration//GEN-END:variables
}
