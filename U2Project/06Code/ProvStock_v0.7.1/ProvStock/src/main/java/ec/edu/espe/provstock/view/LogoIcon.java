package ec.edu.espe.provstock.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import javax.swing.Icon;

/**
 * Logo of ProvStock: a lightning bolt inside a circle. It is drawn with code, so the
 * project does not need image files.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class LogoIcon implements Icon {

    private final int size;

    public LogoIcon(int size) {
        this.size = size;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(x, y);
        g2.setColor(SwingSupport.ACCENT);
        g2.fillOval(0, 0, size, size);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(Math.max(1f, size / 24f)));
        g2.drawOval(1, 1, size - 3, size - 3);

        double s = size / 100.0;
        Polygon bolt = new Polygon();
        bolt.addPoint((int) (58 * s), (int) (12 * s));
        bolt.addPoint((int) (26 * s), (int) (56 * s));
        bolt.addPoint((int) (48 * s), (int) (56 * s));
        bolt.addPoint((int) (40 * s), (int) (88 * s));
        bolt.addPoint((int) (74 * s), (int) (42 * s));
        bolt.addPoint((int) (52 * s), (int) (42 * s));
        g2.setColor(SwingSupport.PRIMARY);
        g2.fillPolygon(bolt);
        g2.dispose();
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
