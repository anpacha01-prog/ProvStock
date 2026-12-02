package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.model.User;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * UC-01 Log in. The password is never compared as plain text: AccessManager.login()
 * calculates the SHA-256 hash of the password with the salt of the user and compares
 * it with the hash saved in user.json.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmLogin extends JFrame {

    private static final int MAXIMUM_ATTEMPTS = 3;

    private final AppContext context;
    private int failedAttempts;

    private JTextField txtUserName;
    private JPasswordField pwdPassword;
    private JCheckBox chkShowPassword;
    private JLabel lblMessage;
    private JButton btnLogin;
    private JButton btnCancel;

    public FrmLogin(AppContext context) {
        this.context = context;
        initComponents();
    }

    private void initComponents() {
        setTitle("ProvStock - Iniciar sesión");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        JPanel pnlLogo = new JPanel(new BorderLayout());
        pnlLogo.setBackground(SwingSupport.PRIMARY);
        pnlLogo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, SwingSupport.ACCENT),
                BorderFactory.createEmptyBorder(22, 20, 18, 20)));
        JLabel lblLogo = new JLabel("ProvStock", new LogoIcon(48), SwingConstants.CENTER);
        lblLogo.setFont(new Font("SansSerif", Font.BOLD, 30));
        lblLogo.setForeground(Color.WHITE);
        lblLogo.setIconTextGap(12);
        JLabel lblSubtitle = new JLabel("Ingrese su usuario y contraseña", SwingConstants.CENTER);
        lblSubtitle.setFont(SwingSupport.SUBTITLE_FONT);
        lblSubtitle.setForeground(new Color(210, 222, 238));
        pnlLogo.add(lblLogo, BorderLayout.CENTER);
        pnlLogo.add(lblSubtitle, BorderLayout.SOUTH);

        txtUserName = new JTextField(20);
        pwdPassword = new JPasswordField(20);
        chkShowPassword = new JCheckBox("Mostrar contraseña");
        chkShowPassword.addActionListener(evt -> chkShowPasswordActionPerformed());

        JPanel pnlData = SwingSupport.createSection("Datos de acceso");
        SwingSupport.addRow(pnlData, 0, "Usuario:", txtUserName);
        SwingSupport.addRow(pnlData, 1, "Contraseña:", pwdPassword);
        SwingSupport.addRow(pnlData, 2, "", chkShowPassword);

        JLabel lblSecurity = new JLabel("<html><center>Las contraseñas se guardan cifradas con "
                + "<b>SHA-256 + salt</b>.<br>Nunca se guardan en texto plano.</center></html>", SwingConstants.CENTER);
        lblSecurity.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblSecurity.setForeground(SwingSupport.SUCCESS);

        lblMessage = new JLabel("<html>&nbsp;<br>&nbsp;</html>", SwingConstants.CENTER);
        lblMessage.setForeground(SwingSupport.DANGER);

        JPanel pnlCenter = new JPanel(new BorderLayout(0, 8));
        pnlCenter.setBorder(BorderFactory.createEmptyBorder(16, 22, 4, 22));
        pnlCenter.add(pnlData, BorderLayout.NORTH);
        pnlCenter.add(lblSecurity, BorderLayout.CENTER);
        pnlCenter.add(lblMessage, BorderLayout.SOUTH);

        btnLogin = SwingSupport.createPrimaryButton("Ingresar");
        btnLogin.addActionListener(evt -> btnLoginActionPerformed());
        btnCancel = SwingSupport.createButton("Salir");
        btnCancel.addActionListener(evt -> System.exit(0));
        pwdPassword.addActionListener(evt -> btnLoginActionPerformed());
        txtUserName.addActionListener(evt -> pwdPassword.requestFocusInWindow());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlLogo, BorderLayout.NORTH);
        getContentPane().add(pnlCenter, BorderLayout.CENTER);
        getContentPane().add(SwingSupport.createButtonBar(btnCancel, btnLogin), BorderLayout.SOUTH);
        getRootPane().setDefaultButton(btnLogin);

        pack();
        setSize(430, getHeight());
        setLocationRelativeTo(null);
    }

    private void chkShowPasswordActionPerformed() {
        pwdPassword.setEchoChar(chkShowPassword.isSelected() ? (char) 0 : '•');
    }

    private void btnLoginActionPerformed() {
        String userName = txtUserName.getText().trim();
        String password = new String(pwdPassword.getPassword());
        if (userName.isEmpty() || password.isEmpty()) {
            lblMessage.setText("Escriba el usuario y la contraseña.");
            return;
        }
        validateUserAndPassword(userName, password);
    }

    private void validateUserAndPassword(String userName, String password) {
        AccessManager accessManager = context.getAccessManager();
        if (accessManager.login(userName, password)) {
            User user = accessManager.getCurrentUser();
            FrmProvStock frmProvStock = new FrmProvStock(context);
            this.setVisible(false);
            frmProvStock.setVisible(true);
            frmProvStock.showWelcome(user);
            this.dispose();
            return;
        }
        failedAttempts++;
        pwdPassword.setText("");
        pwdPassword.requestFocusInWindow();
        if (failedAttempts >= MAXIMUM_ATTEMPTS) {
            SwingSupport.showError(this, "Se superó el número de intentos permitidos (" + MAXIMUM_ATTEMPTS
                    + "). El programa se cerrará.");
            System.exit(0);
        }
        lblMessage.setText("<html><center>Usuario o contraseña incorrectos, o cuenta inactiva.<br>Intentos restantes: "
                + (MAXIMUM_ATTEMPTS - failedAttempts) + "</center></html>");
    }

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        ProvStockSplashScreen.main(args);
    }
}
