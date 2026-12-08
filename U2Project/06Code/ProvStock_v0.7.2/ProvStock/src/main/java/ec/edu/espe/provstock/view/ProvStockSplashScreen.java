package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.persistence.BackupManager;
import ec.edu.espe.provstock.persistence.FileManager;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.IntConsumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Splash screen of ProvStock (JFrame Form). While it is shown, the program connects to the
 * MongoDB Atlas database and loads the data in the background (on the first run the sample
 * data is created). When the load finishes, the button CONTINUAR opens the login window.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProvStockSplashScreen extends javax.swing.JFrame {

    private final AppContext context;

    /**
     * Creates new form ProvStockSplashScreen
     */
    public ProvStockSplashScreen() {
        this.context = new AppContext();
        initComponents();
        lblLogo.setIcon(new LogoIcon(64));
        lblLogo.setIconTextGap(16);
        lblVersion.setText("(C) 2026  ·  ESPE  ·  v" + SwingSupport.VERSION);
    }

    /**
     * Loads the JSON files with a SwingWorker, so the window does not freeze.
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
                } catch (InterruptedException | ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    SwingSupport.showError(ProvStockSplashScreen.this, "No se pudo iniciar ProvStock: "
                            + cause.getMessage() + "\n\nSi el error es de los archivos, revise la carpeta \""
                            + FileManager.DATA_FOLDER + "\" o copie los de la última copia de la carpeta \""
                            + BackupManager.BACKUP_FOLDER + "\".");
                    System.exit(1);
                }
            }
        }.execute();
    }

    private String statusText(int value) {
        if (value <= 12) {
            return "Conectando a MongoDB Atlas...";
        }
        if (value < 35) {
            return "Leyendo usuarios y roles...";
        }
        if (value < 70) {
            return "Cargando productos, clientes y proveedores...";
        }
        return "Reconstruyendo el stock desde los movimientos...";
    }

    /**
     * The same steps as ProvStockApp.loadData(): connection to MongoDB Atlas, sample data on the
     * first run (or the saved data), the JSON backup and an automatic backup (NFR-07).
     */
    private String loadData(IntConsumer progress) throws InterruptedException {
        animate(progress, 0, 12);
        String connection = connectToDatabase();
        animate(progress, 12, 40);
        FileManager fileManager = context.getFileManager();
        if (!fileManager.hasSavedData()) {
            new SampleData(context).load();
            fileManager.saveAll();
            animate(progress, 40, 100);
            return connection + " Primera ejecución: datos de prueba creados.";
        }
        fileManager.loadAll();
        animate(progress, 40, 85);
        if (context.isDatabaseConnected()) {
            //the JSON files get the same data as the database (backup)
            fileManager.saveAll();
        }
        String message = connection + " Datos cargados.";
        try {
            context.getBackupManager().createBackup();
        } catch (IOException e) {
            message += " (No se pudo crear la copia de seguridad.)";
        }
        animate(progress, 85, 100);
        return message;
    }

    /**
     * Connects to MongoDB Atlas. If it fails (no internet, password, IP not allowed in Atlas),
     * the user decides whether to continue only with the JSON files.
     */
    private String connectToDatabase() throws InterruptedException {
        try {
            return context.connectToDatabase();
        } catch (IOException e) {
            if (!askOnScreen("<html><body style='width: 430px'>No se pudo usar la base de datos: " + e.getMessage()
                    + "<br><br><b>¿Continuar con el respaldo en archivos JSON (carpeta \"" + FileManager.DATA_FOLDER
                    + "\")?</b></body></html>")) {
                throw new IllegalStateException("sin conexión a MongoDB Atlas.");
            }
            return "Sin base de datos: se usan los archivos JSON.";
        }
    }

    /**
     * The question is shown in the thread of Swing; the SwingWorker waits for the answer.
     */
    private boolean askOnScreen(String question) throws InterruptedException {
        boolean[] answer = new boolean[1];
        try {
            SwingUtilities.invokeAndWait(() -> answer[0] = SwingSupport.confirm(this, question));
        } catch (InvocationTargetException e) {
            return false;
        }
        return answer[0];
    }

    private void animate(IntConsumer progress, int from, int to) throws InterruptedException {
        for (int value = from; value <= to; value += 3) {
            progress.accept(value);
            Thread.sleep(25);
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

        pnlBackground = new GradientPanel();
        lblLogo = new javax.swing.JLabel();
        lblCompany = new javax.swing.JLabel();
        lblDescription = new javax.swing.JLabel();
        lblTeam = new javax.swing.JLabel();
        lblStatus = new javax.swing.JLabel();
        prgLoad = new javax.swing.JProgressBar();
        lblVersion = new javax.swing.JLabel();
        btnContinue = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("ProvStock");
        setUndecorated(true);

        pnlBackground.setBackground(new java.awt.Color(31, 58, 95));
        lblLogo.setFont(new java.awt.Font("Segoe UI", 1, 46)); // NOI18N
        lblLogo.setForeground(new java.awt.Color(255, 255, 255));
        lblLogo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblLogo.setText("ProvStock");

        lblCompany.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        lblCompany.setForeground(new java.awt.Color(242, 169, 0));
        lblCompany.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblCompany.setText("Prov&Tec Materiales Eléctricos");

        lblDescription.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblDescription.setForeground(new java.awt.Color(210, 222, 238));
        lblDescription.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblDescription.setText("Sistema de ventas e inventario");

        lblTeam.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblTeam.setForeground(new java.awt.Color(210, 222, 238));
        lblTeam.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblTeam.setText("ByteWorks · Pachacama Andres · Parra Carlos · Paucar Matias");

        lblStatus.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(255, 255, 255));
        lblStatus.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblStatus.setText("Iniciando...");


        lblVersion.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        lblVersion.setForeground(new java.awt.Color(180, 195, 215));
        lblVersion.setText("(C) 2026  ·  ESPE  ·  v0.7.2");

        btnContinue.setBackground(new java.awt.Color(242, 169, 0));
        btnContinue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnContinue.setForeground(new java.awt.Color(31, 58, 95));
        btnContinue.setText("CONTINUAR");
        btnContinue.setEnabled(false);
        btnContinue.setFocusPainted(false);
        btnContinue.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnContinueActionPerformed(evt);
            }
        });


        javax.swing.GroupLayout pnlBackgroundLayout = new javax.swing.GroupLayout(pnlBackground);
        pnlBackground.setLayout(pnlBackgroundLayout);
        pnlBackgroundLayout.setHorizontalGroup(
            pnlBackgroundLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addComponent(lblLogo, javax.swing.GroupLayout.PREFERRED_SIZE, 620, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addComponent(lblCompany, javax.swing.GroupLayout.PREFERRED_SIZE, 620, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addComponent(lblDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 620, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addComponent(lblTeam, javax.swing.GroupLayout.PREFERRED_SIZE, 620, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 620, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(40, 40, 40)
                .addComponent(prgLoad, javax.swing.GroupLayout.PREFERRED_SIZE, 540, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 40, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(40, 40, 40)
                .addComponent(lblVersion, javax.swing.GroupLayout.PREFERRED_SIZE, 280, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 300, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(440, 440, 440)
                .addComponent(btnContinue, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 40, Short.MAX_VALUE))
        );
        pnlBackgroundLayout.setVerticalGroup(
            pnlBackgroundLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(40, 40, 40)
                .addComponent(lblLogo, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 250, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(145, 145, 145)
                .addComponent(lblCompany, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 209, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(173, 173, 173)
                .addComponent(lblDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 185, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(197, 197, 197)
                .addComponent(lblTeam, javax.swing.GroupLayout.PREFERRED_SIZE, 20, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 163, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(248, 248, 248)
                .addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 110, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(276, 276, 276)
                .addComponent(prgLoad, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 82, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(318, 318, 318)
                .addComponent(lblVersion, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 40, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(312, 312, 312)
                .addComponent(btnContinue, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 36, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBackground, javax.swing.GroupLayout.PREFERRED_SIZE, 620, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBackground, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnContinueActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnContinueActionPerformed
        FrmLogin frmLogin = new FrmLogin(context);
        this.setVisible(false);
        frmLogin.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnContinueActionPerformed

    /**
     * Blue background with a soft gradient. In the Design view it is shown as a blue JPanel
     * (Code tab: Custom Creation Code = new GradientPanel()).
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
    public static void main(String args[]) {
        SwingSupport.setLookAndFeel();
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                ProvStockSplashScreen splash = new ProvStockSplashScreen();
                splash.setVisible(true);
                splash.startLoading();
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnContinue;
    private javax.swing.JLabel lblCompany;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblLogo;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTeam;
    private javax.swing.JLabel lblVersion;
    private javax.swing.JPanel pnlBackground;
    private javax.swing.JProgressBar prgLoad;
    // End of variables declaration//GEN-END:variables
}
