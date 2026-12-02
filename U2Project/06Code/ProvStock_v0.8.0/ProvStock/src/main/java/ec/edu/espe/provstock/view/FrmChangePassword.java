package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.model.User;
import java.awt.BorderLayout;
import java.awt.Frame;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

/**
 * UC-02 Change my password. The new password is saved encrypted (SHA-256 with a new salt).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class FrmChangePassword extends JDialog {

    private final AppContext context;

    private JPasswordField pwdCurrent;
    private JPasswordField pwdNew;
    private JPasswordField pwdConfirm;

    public FrmChangePassword(Frame owner, AppContext context) {
        super(owner, true);
        this.context = context;
        initComponents();
    }

    private void initComponents() {
        setTitle("Cambiar mi contraseña");
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel pnlHeader = SwingSupport.createHeader("Cambiar mi contraseña",
                "Usuario: " + context.getAccessManager().getCurrentUser().getUsername());

        pwdCurrent = new JPasswordField(18);
        pwdNew = new JPasswordField(18);
        pwdConfirm = new JPasswordField(18);
        JPanel pnlForm = SwingSupport.createSection("Contraseñas");
        SwingSupport.addRow(pnlForm, 0, "Contraseña actual:", pwdCurrent);
        SwingSupport.addRow(pnlForm, 1, "Nueva contraseña:", pwdNew);
        SwingSupport.addRow(pnlForm, 2, "Confirmar nueva:", pwdConfirm);

        JLabel lblNote = new JLabel("<html><small>Mínimo " + User.MINIMUM_PASSWORD_LENGTH
                + " caracteres. Se guarda cifrada con SHA-256 + salt.</small></html>");
        lblNote.setForeground(SwingSupport.SUCCESS);

        JPanel pnlBody = new JPanel(new BorderLayout(0, 8));
        pnlBody.setBorder(BorderFactory.createEmptyBorder(12, 14, 4, 14));
        pnlBody.add(pnlForm, BorderLayout.CENTER);
        pnlBody.add(lblNote, BorderLayout.SOUTH);

        JButton btnSave = SwingSupport.createPrimaryButton("Cambiar contraseña");
        btnSave.addActionListener(evt -> btnSaveActionPerformed());
        JButton btnCancel = SwingSupport.createButton("Cancelar");
        btnCancel.addActionListener(evt -> dispose());

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(pnlHeader, BorderLayout.NORTH);
        getContentPane().add(pnlBody, BorderLayout.CENTER);
        getContentPane().add(SwingSupport.createButtonBar(btnCancel, btnSave), BorderLayout.SOUTH);
        getRootPane().setDefaultButton(btnSave);
        pack();
        setLocationRelativeTo(getOwner());
    }

    private void btnSaveActionPerformed() {
        boolean changed = context.getAccessManager().changeOwnPassword(new String(pwdCurrent.getPassword()),
                new String(pwdNew.getPassword()), new String(pwdConfirm.getPassword()));
        if (changed) {
            SwingSupport.saveData(this, context);
            SwingSupport.showInfo(this, "Contraseña cambiada correctamente.");
            dispose();
        } else {
            SwingSupport.showError(this, "No se cambió la contraseña: la actual es incorrecta, la nueva tiene menos de "
                    + User.MINIMUM_PASSWORD_LENGTH + " caracteres o la confirmación no coincide.");
        }
    }
}
