package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.persistence.BackupManager;
import ec.edu.espe.provstock.persistence.FileManager;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/**
 * Splash screen of ProvStock (JFrame Form), with no progress bar and no button:
 * 1. The cube of 5 x 5 x 5 blocks falls layer by layer. Each layer is a real step of the
 *    loading (MongoDB Atlas, data, JSON backup, backup copy): a layer does not fall until its
 *    step starts, so the cube is the progress bar.
 * 2. Two layers turn like a Rubik's cube and "solve" the cube: the letter P and the stock bars
 *    appear.
 * 3. A light crosses the cube and the name of ProvStock is written letter by letter; it stays
 *    some seconds.
 * 4. The window changes its size until it is the login, and the cube flies to the logo of the
 *    login; then the login opens in the same place.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProvStockSplashScreen extends javax.swing.JFrame {

    private static final int LAYERS = 5;
    private static final int LAYER_MILLISECONDS = 480;
    private static final int BLOCK_DELAY = 38;
    private static final int FALL_MILLISECONDS = 340;
    private static final int SQUASH_MILLISECONDS = 150;
    private static final int TWIST_MILLISECONDS = 520;
    private static final int TYPE_MILLISECONDS = 550;
    private static final int BRAND_MILLISECONDS = 2600;   //the name of ProvStock is shown about 2.6 s
    private static final int MORPH_MILLISECONDS = 800;
    private static final double BLOCK_SIZE = 26;
    private static final double CUBE_X = 170;
    private static final double CUBE_Y = 206;
    private static final String NAME = "ProvStock";
    private static final Cube3D.Twist[] TWISTS = {new Cube3D.Twist(1, 2, 1), new Cube3D.Twist(0, 2, 1)};

    private final AppContext context;
    private final Cube3D cube = Cube3D.logo();
    private final double[] layerStart = new double[LAYERS];
    private final String[] stepText = new String[LAYERS];
    private final boolean[] twistDone = new boolean[TWISTS.length];
    private final Timer animation = new Timer(16, evt -> nextFrame());
    private long startedAt;
    private double elapsed;
    private int steps;
    private boolean loaded;
    private String loadedText;

    //change into the login
    private FrmLogin frmLogin;
    private long morphStartedAt;
    private double morph = -1;
    private Rectangle morphFrom;
    private Rectangle morphTo;
    private Point logoTarget;
    private double logoScale;
    private int headerHeight;
    private Color loginBackground;

    /**
     * Creates new form ProvStockSplashScreen
     */
    public ProvStockSplashScreen() {
        this.context = new AppContext();
        initComponents();
        lblVersion.setText("v" + SwingSupport.VERSION);
        cube.scramble(TWISTS);
        Arrays.fill(layerStart, Double.NaN);
        for (JComponent brand : brandComponents()) {
            brand.setVisible(false);
        }
        lblTitle.setText("");
    }

    private JComponent[] brandComponents() {
        return new JComponent[]{lblFigure, lblTitle, lblCompany, pnlRule, lblTeam, lblMembers};
    }

    /**
     * Starts the animation and loads the data with a SwingWorker, so the window does not freeze.
     */
    public void startLoading() {
        startedAt = System.currentTimeMillis();
        animation.start();
        new SwingWorker<String, String>() {
            @Override
            protected String doInBackground() throws Exception {
                return loadData(this::publishStep);
            }

            private void publishStep(String step) {
                publish(step);
            }

            @Override
            protected void process(List<String> newSteps) {
                for (String step : newSteps) {
                    startStep(step);
                }
            }

            @Override
            protected void done() {
                try {
                    loadedText = get();
                    loaded = true;
                } catch (InterruptedException | ExecutionException e) {
                    animation.stop();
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
     * A step of the loading started: the next layer of the cube can fall. Its text is shown when
     * the layer starts to fall (see showStep).
     */
    private void startStep(String step) {
        if (steps < LAYERS) {
            layerStart[steps] = Math.max(steps * LAYER_MILLISECONDS, elapsed);
            stepText[steps] = step;
            steps++;
        }
    }

    /**
     * The texts at the bottom follow the cube: the step of the layer that is falling now.
     */
    private void showStep() {
        String step;
        String status;
        if (loaded && elapsed >= builtAt()) {
            step = "listo";
            status = loadedText;
        } else {
            int falling = 0;
            while (falling < LAYERS && !Double.isNaN(layerStart[falling]) && layerStart[falling] <= elapsed) {
                falling++;
            }
            if (falling == 0) {
                return;
            }
            step = String.format("capa %02d / %02d", falling, LAYERS);
            status = stepText[falling - 1];
        }
        if (!lblStep.getText().equals(step) || !lblStatus.getText().equals(status)) {
            lblStep.setText(step);
            lblStatus.setText(status);
        }
    }

    // =====================================================================
    // Animation
    // =====================================================================
    /**
     * Time when the last block lands (NaN while a layer is waiting for its step).
     */
    private double builtAt() {
        return layerStart[LAYERS - 1] + 8 * BLOCK_DELAY + FALL_MILLISECONDS + SQUASH_MILLISECONDS;
    }

    private double twistStart(int index) {
        return builtAt() + 80 + index * (TWIST_MILLISECONDS + 50);
    }

    private double brandStart() {
        return twistStart(TWISTS.length) + 10;
    }

    private void nextFrame() {
        long now = System.currentTimeMillis();
        elapsed = now - startedAt;
        if (morph >= 0) {
            moveIntoLogin(now);
            return;
        }
        for (int i = 0; i < TWISTS.length; i++) {
            if (!twistDone[i] && elapsed >= twistStart(i) + TWIST_MILLISECONDS) {
                cube.apply(TWISTS[i]);
                twistDone[i] = true;
            }
        }
        showStep();
        showBrand(elapsed - brandStart());
        if (loaded && elapsed >= brandStart() + BRAND_MILLISECONDS) {
            startMorph(now);
        }
        pnlBackground.repaint();
    }

    /**
     * The name is written letter by letter, then the other texts appear one after the other.
     */
    private void showBrand(double time) {
        if (Double.isNaN(time) || time < 0) {
            return;
        }
        lblFigure.setVisible(true);
        lblTitle.setVisible(true);
        int letters = (int) Math.min(NAME.length(), Math.floor(time / TYPE_MILLISECONDS * NAME.length()) + 1);
        if (!lblTitle.getText().equals(NAME.substring(0, letters))) {
            lblTitle.setText(NAME.substring(0, letters));
        }
        JComponent[] others = {lblCompany, pnlRule, lblTeam, lblMembers};
        for (int i = 0; i < others.length; i++) {
            if (time > TYPE_MILLISECONDS + 80 + i * 110) {
                others[i].setVisible(true);
            }
        }
    }

    /**
     * Where each block is while the cube builds itself: it falls from above, lands and is
     * squashed a little.
     */
    private double[] blockState(Cube3D.Block block) {
        int layer = block.getStartY() + LAYERS / 2;
        if (Double.isNaN(layerStart[layer])) {
            return null;
        }
        double start = layerStart[layer] + (block.getStartX() + block.getStartZ() + 4) * BLOCK_DELAY;
        double fall = (elapsed - start) / FALL_MILLISECONDS;
        if (fall < 0) {
            return null;
        }
        if (fall < 1) {
            return new double[]{7 * (1 - fall * fall), 1};
        }
        double squash = (elapsed - start - FALL_MILLISECONDS) / SQUASH_MILLISECONDS;
        return new double[]{0, squash < 1 ? 1 - 0.2 * Math.sin(Math.PI * squash) : 1};
    }

    private double landedPart() {
        int landed = 0;
        for (Cube3D.Block block : cube.getBlocks()) {
            double[] state = blockState(block);
            if (state != null && state[0] == 0) {
                landed++;
            }
        }
        return landed / (double) cube.getBlocks().size();
    }

    private Cube3D.Shine shine() {
        double time = elapsed - brandStart();
        if (Double.isNaN(time) || time < 0) {
            return null;
        }
        double wave = (time % 1800) / 800;   //a light every 1.8 s while the data is still loading
        return wave <= 1 ? cube.lightWave(wave * 2 - 1) : null;
    }

    // =====================================================================
    // Change into the login
    // =====================================================================
    /**
     * The login is created (hidden) to know its size and where its logo is; the splash will
     * change into it.
     */
    private void startMorph(long now) {
        frmLogin = new FrmLogin(context);
        morphFrom = getBounds();
        morphTo = frmLogin.getContentBoundsOnScreen();
        Point logo = frmLogin.getLogoCenterOnScreen();
        logoTarget = new Point(logo.x - morphTo.x, logo.y - morphTo.y);
        logoScale = Cube3D.scaleFor(cube.getSize(), FrmLogin.LOGO_SIZE);
        headerHeight = frmLogin.getHeaderHeight();
        loginBackground = frmLogin.getContentPane().getBackground();
        for (JComponent component : brandComponents()) {
            component.setVisible(false);
        }
        lblStep.setVisible(false);
        lblStatus.setVisible(false);
        lblVersion.setVisible(false);
        morphStartedAt = now;
        morph = 0;
    }

    private void moveIntoLogin(long now) {
        morph = Cube3D.smooth((now - morphStartedAt) / (double) MORPH_MILLISECONDS);
        setBounds(mix(morphFrom.x, morphTo.x), mix(morphFrom.y, morphTo.y), mix(morphFrom.width, morphTo.width),
                mix(morphFrom.height, morphTo.height));
        pnlBackground.repaint();
        if (now - morphStartedAt >= MORPH_MILLISECONDS) {
            animation.stop();
            frmLogin.setVisible(true);
            this.dispose();
        }
    }

    private int mix(int from, int to) {
        return (int) Math.round(from + (to - from) * morph);
    }

    private static double mix(double from, double to, double part) {
        return from + (to - from) * part;
    }

    private static Color mix(Color from, Color to, double part) {
        return new Color((int) mix(from.getRed(), to.getRed(), part), (int) mix(from.getGreen(), to.getGreen(), part),
                (int) mix(from.getBlue(), to.getBlue(), part));
    }

    // =====================================================================
    // Loading of the data (a step = a layer of the cube)
    // =====================================================================
    /**
     * The same steps as ProvStockApp.loadData(): connection to MongoDB Atlas, sample data on the
     * first run (or the saved data), the JSON backup and an automatic backup (NFR-07).
     */
    private String loadData(java.util.function.Consumer<String> step) throws InterruptedException {
        step.accept("Conectando a MongoDB Atlas...");
        String connection = connectToDatabase();
        FileManager fileManager = context.getFileManager();
        step.accept("Leyendo usuarios, productos y clientes...");
        boolean firstRun = !fileManager.hasSavedData();
        if (firstRun) {
            new SampleData(context).load();
        } else {
            fileManager.loadAll();
        }
        step.accept(firstRun ? "Primera ejecución: datos de prueba creados." : "Ventas, compras y stock listos.");
        if (firstRun || context.isDatabaseConnected()) {
            //the JSON files get the same data as the database (backup)
            step.accept("Guardando el respaldo JSON...");
            fileManager.saveAll();
        } else {
            step.accept("Usando el respaldo JSON...");
        }
        step.accept("Creando copia de seguridad...");
        String message = connection + (firstRun ? " Datos de prueba creados." : " Datos cargados.");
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
        lblStep = new javax.swing.JLabel();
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

        lblStep.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblStep.setForeground(new java.awt.Color(234, 88, 12));
        lblStep.setText("capa 01 / 05");

        lblStatus.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(82, 82, 82));
        lblStatus.setText("Iniciando...");

        lblVersion.setFont(new java.awt.Font("JetBrains Mono", 0, 11)); // NOI18N
        lblVersion.setForeground(new java.awt.Color(82, 82, 82));
        lblVersion.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblVersion.setText("v0.7.11");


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
                .addComponent(lblStep, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 416, Short.MAX_VALUE))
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
                .addGap(344, 344, 344)
                .addComponent(lblStep, javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 40, Short.MAX_VALUE))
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
     * Background of the splash: draws the cube (Cube3D) and, at the end, the header of the login.
     * In the Design view it is shown as a gray JPanel (Code tab: Custom Creation Code =
     * new CubePanel()).
     */
    private class CubePanel extends JPanel {

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (morph >= 0) {
                paintMorph(g2);
            } else {
                g2.setColor(SwingSupport.LINE);
                g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
                paintCube(g2);
            }
            g2.dispose();
        }

        private void paintCube(Graphics2D g2) {
            double landed = landedPart();
            cube.paintShadow(g2, CUBE_X, CUBE_Y, BLOCK_SIZE, 0.75 + 0.45 * landed, 0.04 + 0.08 * landed);
            Cube3D.Twist moving = null;
            double angle = 0;
            for (int i = 0; i < TWISTS.length; i++) {
                double time = elapsed - twistStart(i);
                if (time >= 0 && time < TWIST_MILLISECONDS) {
                    moving = TWISTS[i];
                    angle = TWISTS[i].direction() * Math.PI / 2 * Cube3D.snap(time / TWIST_MILLISECONDS);
                }
            }
            cube.paint(g2, CUBE_X, CUBE_Y, BLOCK_SIZE, moving, angle, ProvStockSplashScreen.this::blockState,
                    shine());
        }

        /**
         * The window becomes the login: white background, black header and the cube in the place
         * of the logo.
         */
        private void paintMorph(Graphics2D g2) {
            int width = ProvStockSplashScreen.this.getWidth();
            int height = ProvStockSplashScreen.this.getHeight();
            g2.setColor(mix(SwingSupport.BACKGROUND, loginBackground, morph));
            g2.fillRect(0, 0, width, height);
            int header = (int) Math.round(mix(0, headerHeight - 4, morph));
            g2.setColor(SwingSupport.INK);
            g2.fillRect(0, 0, width, header);
            g2.setColor(SwingSupport.ACCENT);
            g2.fillRect(0, header, width, (int) Math.round(4 * morph));
            double x = mix(CUBE_X, logoTarget.x, morph);
            double y = mix(CUBE_Y, logoTarget.y, morph);
            double scale = mix(BLOCK_SIZE, logoScale, morph);
            cube.paintShadow(g2, x, y, scale, 1.2, 0.12 * (1 - morph));
            cube.paint(g2, x, y, scale, null, 0, null, null);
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
    private javax.swing.JLabel lblStep;
    private javax.swing.JLabel lblTeam;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblVersion;
    private javax.swing.JPanel pnlBackground;
    private javax.swing.JPanel pnlRule;
    // End of variables declaration//GEN-END:variables
}
