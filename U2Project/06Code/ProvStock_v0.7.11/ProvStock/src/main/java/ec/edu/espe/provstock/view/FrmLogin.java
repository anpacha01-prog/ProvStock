package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.model.User;
import java.awt.Cursor;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import javax.swing.SwingUtilities;

/**
 * Login window (JFrame Form). The password is checked with the PBKDF2 hash and the salt
 * saved with the user (AccessManager.login() and PasswordHasher). After 3 wrong attempts the
 * account is locked for 15 minutes; the lock is saved in the database, so it is still there if
 * the program is opened again or in another computer. A user with an initial password must
 * change it before the main window opens.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmLogin extends javax.swing.JFrame {

    public static final int LOGO_SIZE = 48;

    private final AppContext context;
    private int failedAttempts;

    /**
     * Creates new form FrmLogin
     */
    public FrmLogin(AppContext context) {
        this.context = context;
        initComponents();
        SwingSupport.applyStyle(getContentPane());
        //the same cube of the splash screen, alive (see CubeIcon)
        lblLogo.setIcon(new CubeIcon(Cube3D.logo(), LOGO_SIZE).animate(lblLogo));
        lblLogo.setIconTextGap(12);
        getRootPane().setDefaultButton(btnLogin);
    }

    // =====================================================================
    // Data for the splash screen, which changes into this window
    // =====================================================================
    /**
     * Place and size of the inside of the window (without the title bar), on the screen.
     */
    public Rectangle getContentBoundsOnScreen() {
        Point origin = SwingUtilities.convertPoint(getContentPane(), 0, 0, this);
        return new Rectangle(getX() + origin.x, getY() + origin.y, getContentPane().getWidth(),
                getContentPane().getHeight());
    }

    /**
     * Center of the cube of the logo, on the screen.
     */
    public Point getLogoCenterOnScreen() {
        Rectangle view = new Rectangle(lblLogo.getWidth(), lblLogo.getHeight());
        Insets insets = lblLogo.getInsets();
        view.x += insets.left;
        view.y += insets.top;
        view.width -= insets.left + insets.right;
        view.height -= insets.top + insets.bottom;
        Rectangle icon = new Rectangle();
        SwingUtilities.layoutCompoundLabel(lblLogo, lblLogo.getFontMetrics(lblLogo.getFont()), lblLogo.getText(),
                lblLogo.getIcon(), lblLogo.getVerticalAlignment(), lblLogo.getHorizontalAlignment(),
                lblLogo.getVerticalTextPosition(), lblLogo.getHorizontalTextPosition(), view, icon, new Rectangle(),
                lblLogo.getIconTextGap());
        Point center = SwingUtilities.convertPoint(lblLogo, icon.x + icon.width / 2, icon.y + icon.height / 2, this);
        return new Point(getX() + center.x, getY() + center.y);
    }

    /**
     * Height of the black header and the orange line under it.
     */
    public int getHeaderHeight() {
        return pnlHeader.getHeight() + pnlAccent.getHeight();
    }

    private void login() {
        String userName = txtUserName.getText().trim();
        String password = new String(pwdPassword.getPassword());
        if (userName.isEmpty() || password.isEmpty()) {
            lblMessage.setText("Escriba el usuario y la contraseña.");
            return;
        }
        validateUserAndPassword(userName, password);
    }

    private void validateUserAndPassword(String userName, String password) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        boolean correct = context.login(userName, password);
        setCursor(Cursor.getDefaultCursor());
        pwdPassword.setText("");
        if (correct) {
            failedAttempts = 0;
            lblMessage.setText(" ");
            openProgram();
            return;
        }
        failedAttempts++;
        showLoginError(userName);
        pwdPassword.requestFocusInWindow();
    }

    /**
     * A user with an initial password writes a new one first; without it, the login comes back.
     */
    private void openProgram() {
        AccessManager accessManager = context.getAccessManager();
        if (!accessManager.getCurrentUser().isPasswordChangeRequired()) {
            openMainWindow();
            return;
        }
        FrmChangePassword frmChangePassword = new FrmChangePassword(context);
        frmChangePassword.requireChange(changed -> {
            if (changed) {
                openMainWindow();
            } else {
                accessManager.logout();
                this.setVisible(true);
            }
        });
        frmChangePassword.setLocationRelativeTo(this);
        this.setVisible(false);
        frmChangePassword.setVisible(true);
    }

    private void openMainWindow() {
        FrmProvStock frmProvStock = new FrmProvStock(context);
        this.setVisible(false);
        frmProvStock.setVisible(true);
        this.dispose();
    }

    private void showLoginError(String userName) {
        AccessManager accessManager = context.getAccessManager();
        boolean locked = accessManager.isLocked(userName);
        String lockText = !locked ? "" : "La cuenta \"" + userName + "\" está bloqueada hasta las "
                + TextFormat.time(accessManager.findUser(userName).getLockedUntil());
        if (failedAttempts >= AccessManager.MAXIMUM_ATTEMPTS) {
            SwingSupport.showError(this, "Se superó el número de intentos permitidos ("
                    + AccessManager.MAXIMUM_ATTEMPTS + "). El programa se cerrará."
                    + (locked ? "\n" + lockText + ", aunque vuelva a abrir el programa." : ""));
            System.exit(0);
        }
        if (locked) {
            lblMessage.setText("<html><center>" + lockText + ".<br>La propietaria puede restablecer la contraseña."
                    + "</center></html>");
            return;
        }
        User user = accessManager.isRegistered(userName) ? accessManager.findUser(userName) : null;
        int attempts = Math.max(failedAttempts, user == null ? 0 : user.getFailedAttempts());
        lblMessage.setText("<html><center>Usuario o contraseña incorrectos, o cuenta inactiva.<br>Intentos restantes: "
                + (AccessManager.MAXIMUM_ATTEMPTS - attempts) + "</center></html>");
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
        lblLogo = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        pnlAccent = new javax.swing.JPanel();
        lblAccessData = new javax.swing.JLabel();
        lblUserName = new javax.swing.JLabel();
        txtUserName = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        pwdPassword = new javax.swing.JPasswordField();
        chkShowPassword = new javax.swing.JCheckBox();
        lblSecurity = new javax.swing.JLabel();
        lblMessage = new javax.swing.JLabel();
        btnCancel = new javax.swing.JButton();
        btnLogin = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("ProvStock - Iniciar sesión");
        setResizable(false);

        pnlHeader.setBackground(new java.awt.Color(17, 17, 17));
        lblLogo.setFont(new java.awt.Font("Space Grotesk", 1, 30)); // NOI18N
        lblLogo.setForeground(new java.awt.Color(255, 255, 255));
        lblLogo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblLogo.setText("ProvStock");

        lblSubtitle.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(196, 196, 196));
        lblSubtitle.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblSubtitle.setText("Ingrese su usuario y contraseña");


        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addComponent(lblLogo, javax.swing.GroupLayout.PREFERRED_SIZE, 430, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 430, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        pnlHeaderLayout.setVerticalGroup(
            pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(lblLogo, javax.swing.GroupLayout.PREFERRED_SIZE, 56, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 46, Short.MAX_VALUE))
            .addGroup(pnlHeaderLayout.createSequentialGroup()
                .addGap(80, 80, 80)
                .addComponent(lblSubtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 18, Short.MAX_VALUE))
        );

        pnlAccent.setBackground(new java.awt.Color(234, 88, 12));

        javax.swing.GroupLayout pnlAccentLayout = new javax.swing.GroupLayout(pnlAccent);
        pnlAccent.setLayout(pnlAccentLayout);
        pnlAccentLayout.setHorizontalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 430, Short.MAX_VALUE)
        );
        pnlAccentLayout.setVerticalGroup(
            pnlAccentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 4, Short.MAX_VALUE)
        );

        lblAccessData.setFont(new java.awt.Font("Inter", 1, 13)); // NOI18N
        lblAccessData.setForeground(new java.awt.Color(17, 17, 17));
        lblAccessData.setText("Datos de acceso");

        lblUserName.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblUserName.setText("Usuario:");

        txtUserName.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtUserNameActionPerformed(evt);
            }
        });

        lblPassword.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblPassword.setText("Contraseña:");

        pwdPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                pwdPasswordActionPerformed(evt);
            }
        });

        chkShowPassword.setText("Mostrar contraseña");
        chkShowPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                chkShowPasswordActionPerformed(evt);
            }
        });

        lblSecurity.setFont(new java.awt.Font("Inter", 0, 11)); // NOI18N
        lblSecurity.setForeground(new java.awt.Color(21, 128, 61));
        lblSecurity.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblSecurity.setText("<html><center>Las contraseñas se guardan como hash <b>PBKDF2 + salt</b>.<br>Nunca se guardan en texto plano.</center></html>");

        lblMessage.setFont(new java.awt.Font("Inter", 0, 12)); // NOI18N
        lblMessage.setForeground(new java.awt.Color(185, 28, 28));
        lblMessage.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblMessage.setText(" ");

        btnCancel.setText("Salir");
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });

        btnLogin.setBackground(new java.awt.Color(234, 88, 12));
        btnLogin.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        btnLogin.setForeground(new java.awt.Color(255, 255, 255));
        btnLogin.setText("Ingresar");
        btnLogin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoginActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 430, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 430, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(lblAccessData, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 200, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(lblUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 305, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(125, 125, 125)
                .addComponent(txtUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 270, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 35, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addComponent(lblPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 305, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(125, 125, 125)
                .addComponent(pwdPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 270, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 35, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(121, 121, 121)
                .addComponent(chkShowPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 109, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(lblSecurity, javax.swing.GroupLayout.PREFERRED_SIZE, 430, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addComponent(lblMessage, javax.swing.GroupLayout.PREFERRED_SIZE, 430, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(205, 205, 205)
                .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 130, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(310, 310, 310)
                .addComponent(btnLogin, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 25, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 280, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(120, 120, 120)
                .addComponent(pnlAccent, javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 276, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(138, 138, 138)
                .addComponent(lblAccessData, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 240, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(170, 170, 170)
                .addComponent(lblUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 202, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(170, 170, 170)
                .addComponent(txtUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 202, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(206, 206, 206)
                .addComponent(lblPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 166, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(206, 206, 206)
                .addComponent(pwdPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 166, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(240, 240, 240)
                .addComponent(chkShowPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 136, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(270, 270, 270)
                .addComponent(lblSecurity, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 94, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(308, 308, 308)
                .addComponent(lblMessage, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 56, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(350, 350, 350)
                .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 18, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(350, 350, 350)
                .addComponent(btnLogin, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 18, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void txtUserNameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtUserNameActionPerformed
        pwdPassword.requestFocusInWindow();
    }//GEN-LAST:event_txtUserNameActionPerformed

    private void pwdPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_pwdPasswordActionPerformed
        login();
    }//GEN-LAST:event_pwdPasswordActionPerformed

    private void chkShowPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_chkShowPasswordActionPerformed
        pwdPassword.setEchoChar(chkShowPassword.isSelected() ? (char) 0 : '•');
    }//GEN-LAST:event_chkShowPasswordActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        System.exit(0);
    }//GEN-LAST:event_btnCancelActionPerformed

    private void btnLoginActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoginActionPerformed
        login();
    }//GEN-LAST:event_btnLoginActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        ProvStockSplashScreen.main(args);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnLogin;
    private javax.swing.JCheckBox chkShowPassword;
    private javax.swing.JLabel lblAccessData;
    private javax.swing.JLabel lblLogo;
    private javax.swing.JLabel lblMessage;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblSecurity;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblUserName;
    private javax.swing.JPanel pnlAccent;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPasswordField pwdPassword;
    private javax.swing.JTextField txtUserName;
    // End of variables declaration//GEN-END:variables
}
