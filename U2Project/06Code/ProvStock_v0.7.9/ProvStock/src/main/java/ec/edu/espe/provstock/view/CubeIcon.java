package ec.edu.espe.provstock.view;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Random;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Logo of ProvStock: the cube of blocks (Cube3D), as the icon of a JLabel. It is drawn with
 * code, so it looks sharp at any size and needs no image file.
 * With animate(), the cube is alive: every few seconds a layer turns like a Rubik's cube and
 * then turns back, a light crosses it, and it turns at once when the mouse passes over it.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class CubeIcon implements Icon {

    private static final int TWIST_MILLISECONDS = 560;
    private static final int SHINE_MILLISECONDS = 900;
    private static final int SHINE_PERIOD = 7000;

    private final Cube3D cube;
    private final int size;
    private final double scale;
    private final Random random = new Random();
    private Timer timer;
    private Cube3D.Twist moving;
    private Cube3D.Twist undo;
    private long twistStartedAt;
    private long nextTwistAt;
    private long shineStartedAt;

    public CubeIcon(Cube3D cube, int size) {
        this.cube = cube;
        this.size = size;
        this.scale = Cube3D.scaleFor(cube.getSize(), size);
    }

    /**
     * Makes the cube move inside the component. The timer stops by itself when the window of the
     * component is closed.
     */
    public CubeIcon animate(JComponent component) {
        long now = System.currentTimeMillis();
        nextTwistAt = now + 1500;
        shineStartedAt = now + 500;
        timer = new Timer(16, evt -> component.repaint());
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent evt) {
                turn(System.currentTimeMillis());
            }
        });
        component.addHierarchyListener(evt -> {
            if ((evt.getChangeFlags() & HierarchyEvent.DISPLAYABILITY_CHANGED) != 0) {
                if (component.isDisplayable()) {
                    timer.start();
                } else {
                    timer.stop();
                }
            }
        });
        if (component.isDisplayable()) {
            timer.start();
        }
        return this;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        long now = System.currentTimeMillis();
        if (timer != null) {
            update(now);
        }
        Graphics2D g2 = (Graphics2D) graphics;
        double centerX = x + size / 2.0;
        double centerY = y + size / 2.0;
        cube.paintShadow(g2, centerX, centerY, scale, 1.12, 0.08);
        double angle = 0;
        if (moving != null) {
            angle = moving.direction() * Math.PI / 2 * Cube3D.snap((now - twistStartedAt) / (double) TWIST_MILLISECONDS);
        }
        cube.paint(g2, centerX, centerY, scale, moving, angle, null, shine(now));
    }

    private void update(long now) {
        if (moving != null && now - twistStartedAt >= TWIST_MILLISECONDS) {
            cube.apply(moving);
            moving = null;
        }
        if (moving == null && now >= nextTwistAt) {
            turn(now);
        }
        if (now - shineStartedAt > SHINE_PERIOD) {
            shineStartedAt = now;
        }
    }

    /**
     * A random layer turns; the next turn puts it back, so the logo never stays mixed.
     */
    private void turn(long now) {
        if (moving != null || timer == null) {
            return;
        }
        if (undo != null) {
            moving = undo;
            undo = null;
            nextTwistAt = now + 2600 + random.nextInt(1200);
        } else {
            int half = cube.getSize() / 2;
            moving = new Cube3D.Twist(random.nextInt(3), random.nextInt(2 * half + 1) - half,
                    random.nextBoolean() ? 1 : -1);
            undo = moving.inverse();
            nextTwistAt = now + TWIST_MILLISECONDS + 900 + random.nextInt(600);
        }
        twistStartedAt = now;
    }

    private Cube3D.Shine shine(long now) {
        double progress = (now - shineStartedAt) / (double) SHINE_MILLISECONDS;
        if (timer == null || progress < 0 || progress > 1) {
            return null;
        }
        return cube.lightWave(progress * 2 - 1);
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
