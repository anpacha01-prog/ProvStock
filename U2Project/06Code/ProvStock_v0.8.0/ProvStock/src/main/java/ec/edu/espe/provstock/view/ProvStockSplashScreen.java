package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.persistence.BackupManager;
import ec.edu.espe.provstock.persistence.FileManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.io.IOException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

/**
 * Splash screen of ProvStock. While it is shown, the data of the JSON files is loaded
 * (on the first run the sample data is created). When the load finishes, the button
 * CONTINUAR opens the login window, the same as in ContactsBookSplashScreen.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProvStockSplashScreen extends JFrame {

    private final AppContext context;

    private JProgressBar prgLoad;
    private JLabel lblStatus;
    private JButton btnContinue;

    public ProvStockSplashScreen() {
        this.context = new AppContext();
        initComponents();
    }

    private void initComponents() {
        setTitle("ProvStock");
        setUndecorated(true);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel pnlBackground = new GradientPanel();
        pnlBackground.setLayout(new BorderLayout());
        pnlBackground.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SwingSupport.ACCENT, 3),
                BorderFactory.createEmptyBorder(28, 36, 22, 36)));

        JPanel pnlTexts = new JPanel(new GridLayout(0, 1, 0, 2));
        pnlTexts.setOpaque(false);
        pnlTexts.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        JLabel lblLogo = createLabel("ProvStock", 46, Font.BOLD, Color.WHITE);
        lblLogo.setIcon(new LogoIcon(64));
        lblLogo.setIconTextGap(16);
        JLabel lblCompany = createLabel("Prov&Tec Materiales Eléctricos", 18, Font.PLAIN, SwingSupport.ACCENT);
        JLabel lblDescription = createLabel("Sistema de ventas e inventario", 14, Font.PLAIN,
                new Color(210, 222, 238));
        JLabel lblTeam = createLabel("ByteWorks · Pachacama Andres · Parra Carlos · Paucar Matias", 12,
                Font.PLAIN, new Color(210, 222, 238));
        pnlTexts.add(lblCompany);
        pnlTexts.add(lblDescription);
        pnlTexts.add(lblTeam);
        JPanel pnlCenter = new JPanel(new BorderLayout(0, 14));
        pnlCenter.setOpaque(false);
        pnlCenter.add(lblLogo, BorderLayout.CENTER);
        pnlCenter.add(pnlTexts, BorderLayout.SOUTH);
        pnlBackground.add(pnlCenter, BorderLayout.CENTER);

        prgLoad = new JProgressBar(0, 100);
        prgLoad.setStringPainted(false);
        prgLoad.setForeground(SwingSupport.ACCENT);
        prgLoad.setPreferredSize(new Dimension(420, 22));

        lblStatus = createLabel("Iniciando...", 12, Font.PLAIN, Color.WHITE);
        JLabel lblVersion = createLabel("(C) 2026  ·  ESPE  ·  v" + SwingSupport.VERSION, 11, Font.PLAIN,
                new Color(180, 195, 215));

        btnContinue = SwingSupport.createPrimaryButton("CONTINUAR");
        btnContinue.setBackground(SwingSupport.ACCENT);
        btnContinue.setForeground(SwingSupport.PRIMARY);
        btnContinue.setEnabled(false);
        btnContinue.addActionListener(evt -> btnContinueActionPerformed());

        JPanel pnlBottom = new JPanel(new BorderLayout(0, 8));
        pnlBottom.setOpaque(false);
        pnlBottom.add(lblStatus, BorderLayout.NORTH);
        pnlBottom.add(prgLoad, BorderLayout.CENTER);
        JPanel pnlFooter = new JPanel(new BorderLayout());
        pnlFooter.setOpaque(false);
        pnlFooter.add(lblVersion, BorderLayout.WEST);
        pnlFooter.add(btnContinue, BorderLayout.EAST);
        pnlBottom.add(pnlFooter, BorderLayout.SOUTH);
        pnlBackground.add(pnlBottom, BorderLayout.SOUTH);

        setContentPane(pnlBackground);
        setSize(620, 380);
        setLocationRelativeTo(null);
    }

    private JLabel createLabel(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(new Font("SansSerif", style, size));
        label.setForeground(color);
        return label;
    }

    /**
     * Loads the JSON files in the background so the window does not freeze.
     */
    public void startLoading() {
        new SwingWorker<String, Integer>() {
            @Override
            protected String doInBackground() throws Exception {
                return loadData(this::publishProgress);
            }

            private void publishProgress(int value) {
                publish(value);
            }

            @Override
            protected void process(List<Integer> values) {
                int value = values.get(values.size() - 1);
                prgLoad.setValue(value);
                lblStatus.setText(statusText(value));
            }

            @Override
            protected void done() {
                try {
                    String message = get();
                    prgLoad.setValue(100);
                    lblStatus.setText(message);
                    btnContinue.setEnabled(true);
                    btnContinue.requestFocusInWindow();
                    getRootPane().setDefaultButton(btnContinue);
                } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    SwingSupport.showError(ProvStockSplashScreen.this, "Error al leer los datos: "
                            + cause.getMessage() + "\n\nRevise los archivos de la carpeta \"" + FileManager.DATA_FOLDER
                            + "\" o copie los de la última copia de la carpeta \"" + BackupManager.BACKUP_FOLDER + "\".");
                    System.exit(1);
                }
            }
        }.execute();
    }

    private String statusText(int value) {
        if (value < 35) {
            return "Leyendo usuarios y roles...";
        }
        if (value < 70) {
            return "Cargando productos, clientes y proveedores...";
        }
        return "Reconstruyendo el stock desde los movimientos...";
    }

    /**
     * The same steps as ProvStockApp.loadData(): sample data on the first run, or the JSON files
     * and an automatic backup (NFR-07).
     */
    private String loadData(java.util.function.IntConsumer progress) throws InterruptedException {
        animate(progress, 0, 40);
        FileManager fileManager = context.getFileManager();
        if (!fileManager.hasSavedData()) {
            new SampleData(context).load();
            fileManager.saveAll();
            animate(progress, 40, 100);
            return "Primera ejecución: se crearon los datos de prueba (usuario owner / Owner2026).";
        }
        fileManager.loadAll();
        animate(progress, 40, 85);
        String message = "Datos cargados desde la carpeta \"" + FileManager.DATA_FOLDER + "\".";
        try {
            context.getBackupManager().createBackup();
            message += " Copia de seguridad creada.";
        } catch (IOException e) {
            message += " (No se pudo crear la copia de seguridad.)";
        }
        animate(progress, 85, 100);
        return message;
    }

    private void animate(java.util.function.IntConsumer progress, int from, int to) throws InterruptedException {
        for (int value = from; value <= to; value += 3) {
            progress.accept(value);
            Thread.sleep(25);
        }
    }

    private void btnContinueActionPerformed() {
        FrmLogin frmLogin = new FrmLogin(context);
        this.setVisible(false);
        frmLogin.setVisible(true);
        this.dispose();
    }

    /**
     * Blue background with a soft gradient.
     */
    private static class GradientPanel extends JPanel {

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, SwingSupport.PRIMARY, getWidth(), getHeight(),
                    SwingSupport.PRIMARY_LIGHT));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        SwingSupport.setLookAndFeel();
        java.awt.EventQueue.invokeLater(() -> {
            ProvStockSplashScreen splash = new ProvStockSplashScreen();
            splash.setVisible(true);
            splash.startLoading();
        });
    }
}
