package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.persistence.BackupManager;
import ec.edu.espe.provstock.persistence.FileManager;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/**
 * Splash screen of ProvStock (JFrame Form). An orange cube builds itself block by block (the
 * stock of the warehouse) while the program connects to MongoDB Atlas and loads the data in the
 * background. It stays at least 5 seconds and then opens the login by itself: there is no
 * progress bar and no button.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProvStockSplashScreen extends javax.swing.JFrame {

    private static final int MINIMUM_MILLISECONDS = 5000;

    private final AppContext context;
    private long shownAt;

    /**
     * Creates new form ProvStockSplashScreen
     */
    public ProvStockSplashScreen() {
        this.context = new AppContext();
        initComponents();
        lblVersion.setText("v" + SwingSupport.VERSION);
    }

    /**
     * Starts the animation of the cube and loads the data with a SwingWorker, so the window
     * does not freeze.
     */
    public void startLoading() {
        shownAt = System.currentTimeMillis();
        ((CubePanel) pnlBackground).start();
        new SwingWorker<String, String>() {
            @Override
            protected String doInBackground() throws Exception {
                return loadData(this::publishStep);
            }

            private void publishStep(String step) {
                publish(step);
            }

            @Override
            protected void process(List<String> steps) {
                lblStatus.setText(steps.get(steps.size() - 1));
            }

            @Override
            protected void done() {
                try {
                    lblStatus.setText(get());
                    openLoginAfterMinimumTime();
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

    /**
     * The splash stays at least 5 seconds, so the cube can finish; then the login opens by itself.
     */
    private void openLoginAfterMinimumTime() {
        int waiting = (int) Math.max(0, MINIMUM_MILLISECONDS - (System.currentTimeMillis() - shownAt));
        Timer timer = new Timer(waiting, evt -> openLogin());
        timer.setRepeats(false);
        timer.start();
    }

    private void openLogin() {
        ((CubePanel) pnlBackground).stop();
        FrmLogin frmLogin = new FrmLogin(context);
        this.setVisible(false);
        frmLogin.setVisible(true);
        this.dispose();
    }

    /**
     * The same steps as ProvStockApp.loadData(): connection to MongoDB Atlas, sample data on the
     * first run (or the saved data), the JSON backup and an automatic backup (NFR-07).
     */
    private String loadData(java.util.function.Consumer<String> step) throws InterruptedException {
        step.accept("Conectando a MongoDB Atlas...");
        String connection = connectToDatabase();
        FileManager fileManager = context.getFileManager();
        step.accept("Leyendo usuarios, productos y ventas...");
        if (!fileManager.hasSavedData()) {
            new SampleData(context).load();
            fileManager.saveAll();
            return connection + " Primera ejecución: datos de prueba creados.";
        }
        fileManager.loadAll();
        if (context.isDatabaseConnected()) {
            //the JSON files get the same data as the database (backup)
            step.accept("Actualizando el respaldo JSON...");
            fileManager.saveAll();
        }
        String message = connection + " Datos cargados.";
        try {
            context.getBackupManager().createBackup();
        } catch (IOException e) {
            message += " (No se pudo crear la copia de seguridad.)";
        }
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

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBackground = new CubePanel();
        lblFigure = new javax.swing.JLabel();
        lblTitle = new javax.swing.JLabel();
        lblCompany = new javax.swing.JLabel();
        pnlRule = new javax.swing.JPanel();
        lblTeam = new javax.swing.JLabel();
        lblMembers = new javax.swing.JLabel();
        lblStatus = new javax.swing.JLabel();
        lblVersion = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("ProvStock");
        setUndecorated(true);

        pnlBackground.setBackground(new java.awt.Color(234, 234, 234));
        lblFigure.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblFigure.setForeground(new java.awt.Color(234, 88, 12));
        lblFigure.setText("fig. 01 · ventas e inventario");

        lblTitle.setFont(new java.awt.Font("Space Grotesk", 1, 46)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(17, 17, 17));
        lblTitle.setText("ProvStock");

        lblCompany.setFont(new java.awt.Font("Inter", 0, 15)); // NOI18N
        lblCompany.setForeground(new java.awt.Color(82, 82, 82));
        lblCompany.setText("Prov&Tec Materiales Eléctricos");

        pnlRule.setBackground(new java.awt.Color(234, 88, 12));

        javax.swing.GroupLayout pnlRuleLayout = new javax.swing.GroupLayout(pnlRule);
        pnlRule.setLayout(pnlRuleLayout);
        pnlRuleLayout.setHorizontalGroup(
            pnlRuleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 56, Short.MAX_VALUE)
        );
        pnlRuleLayout.setVerticalGroup(
            pnlRuleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 3, Short.MAX_VALUE)
        );

        lblTeam.setFont(new java.awt.Font("Inter", 1, 12)); // NOI18N
        lblTeam.setForeground(new java.awt.Color(17, 17, 17));
        lblTeam.setText("ByteWorks · ESPE");

        lblMembers.setFont(new java.awt.Font("Inter", 0, 11)); // NOI18N
        lblMembers.setForeground(new java.awt.Color(82, 82, 82));
        lblMembers.setText("Pachacama Andres · Parra Carlos · Paucar Matias");

        lblStatus.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(82, 82, 82));
        lblStatus.setText("Iniciando...");

        lblVersion.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblVersion.setForeground(new java.awt.Color(82, 82, 82));
        lblVersion.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblVersion.setText("v0.7.3");


        javax.swing.GroupLayout pnlBackgroundLayout = new javax.swing.GroupLayout(pnlBackground);
        pnlBackground.setLayout(pnlBackgroundLayout);
        pnlBackgroundLayout.setHorizontalGroup(
            pnlBackgroundLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(330, 330, 330)
                .addComponent(lblFigure, javax.swing.GroupLayout.PREFERRED_SIZE, 290, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 20, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(328, 328, 328)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 12, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(330, 330, 330)
                .addComponent(lblCompany, javax.swing.GroupLayout.PREFERRED_SIZE, 290, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 20, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(330, 330, 330)
                .addComponent(pnlRule, javax.swing.GroupLayout.PREFERRED_SIZE, 56, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 254, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(330, 330, 330)
                .addComponent(lblTeam, javax.swing.GroupLayout.PREFERRED_SIZE, 290, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 20, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(330, 330, 330)
                .addComponent(lblMembers, javax.swing.GroupLayout.PREFERRED_SIZE, 290, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 20, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 460, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 156, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(500, 500, 500)
                .addComponent(lblVersion, javax.swing.GroupLayout.PREFERRED_SIZE, 116, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 24, Short.MAX_VALUE))
        );
        pnlBackgroundLayout.setVerticalGroup(
            pnlBackgroundLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(104, 104, 104)
                .addComponent(lblFigure, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 278, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(122, 122, 122)
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 56, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 222, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(180, 180, 180)
                .addComponent(lblCompany, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 198, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(214, 214, 214)
                .addComponent(pnlRule, javax.swing.GroupLayout.PREFERRED_SIZE, 3, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 183, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(228, 228, 228)
                .addComponent(lblTeam, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 154, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(248, 248, 248)
                .addComponent(lblMembers, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 134, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(364, 364, 364)
                .addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 18, Short.MAX_VALUE))
            .addGroup(pnlBackgroundLayout.createSequentialGroup()
                .addGap(364, 364, 364)
                .addComponent(lblVersion, javax.swing.GroupLayout.PREFERRED_SIZE, 18, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 18, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBackground, javax.swing.GroupLayout.PREFERRED_SIZE, 640, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBackground, javax.swing.GroupLayout.PREFERRED_SIZE, 400, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents



    /**
     * Stone gray background with the cube of 5 x 5 x 5 orange blocks. The blocks fall into their
     * place layer by layer (about 3 seconds); then a light crosses the top of the cube.
     * In the Design view it is shown as a gray JPanel (Code tab: Custom Creation Code =
     * new CubePanel()).
     */
    private static class CubePanel extends JPanel {

        private static final int BLOCKS = 5;
        private static final double BLOCK_SIZE = 26;
        private static final double STAGGER = 0.021;
        private static final double FALL = 0.35;
        private static final double SHINE_PERIOD = 1.8;

        private final int[][] order = CubeDrawing.order(BLOCKS);
        private final double[] progress = new double[order.length];
        private final double[] shine = new double[order.length];
        private final Timer timer = new Timer(16, evt -> repaint());
        private long startedAt;

        void start() {
            startedAt = System.currentTimeMillis();
            timer.start();
        }

        void stop() {
            timer.stop();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics;
            g2.setColor(SwingSupport.LINE);
            g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            double seconds = startedAt == 0 ? 99 : (System.currentTimeMillis() - startedAt) / 1000.0;
            double built = order.length * STAGGER + FALL;
            for (int i = 0; i < order.length; i++) {
                progress[i] = (seconds - i * STAGGER) / FALL;
                shine[i] = 0;
                if (seconds > built && order[i][1] == BLOCKS - 1) {
                    //diagonal light over the top layer
                    double wave = ((seconds - built) % SHINE_PERIOD) / SHINE_PERIOD * (2 * BLOCKS + 4) - 2;
                    double distance = Math.abs(order[i][0] + order[i][2] - wave);
                    shine[i] = Math.max(0, 1 - distance / 1.6) * 0.8;
                }
            }
            CubeDrawing.paint(g2, 170, 206, BLOCK_SIZE, BLOCKS, progress, 120, shine);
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
    private javax.swing.JLabel lblCompany;
    private javax.swing.JLabel lblFigure;
    private javax.swing.JLabel lblMembers;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTeam;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblVersion;
    private javax.swing.JPanel pnlBackground;
    private javax.swing.JPanel pnlRule;
    // End of variables declaration//GEN-END:variables
}
