package ec.edu.espe.provstock.view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;

/**
 * Draws the logo of ProvStock: an isometric cube made of orange blocks, like boxes in a
 * warehouse (the stock). The splash screen uses it to show the cube building itself block by
 * block; LogoIcon uses it to draw the finished cube.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
final class CubeDrawing {

    static final Color TOP = new Color(0xF9, 0x73, 0x16);
    static final Color LEFT = SwingSupport.ACCENT;
    static final Color RIGHT = new Color(0xC2, 0x41, 0x0C);
    private static final double COS30 = Math.cos(Math.toRadians(30));

    private CubeDrawing() {
    }

    /**
     * @param centerX center of the cube on the screen
     * @param centerY center of the cube on the screen
     * @param blockSize side of each block in pixels
     * @param blocks blocks per side (the cube has blocks x blocks x blocks)
     * @param progress how much each block has appeared, from 0 (not yet) to 1 (in its place),
     *        in the order of {@link #order(int)}; null draws the finished cube
     * @param dropHeight pixels that a block falls before it reaches its place
     * @param shine from 0 to 1, brightness added to the top faces (light that crosses the cube)
     */
    static void paint(Graphics2D graphics, double centerX, double centerY, double blockSize, int blocks,
            double[] progress, double dropHeight, double[] shine) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new BasicStroke((float) Math.max(0.6, blockSize / 14)));
        double a = blockSize * COS30;
        double b = blockSize / 2;
        //the middle of the cube is moved to (centerX, centerY)
        double originX = centerX;
        double originY = centerY - (blocks * b) + (blocks * blockSize) / 2.0;
        int[][] order = order(blocks);
        for (int i = 0; i < order.length; i++) {
            double appear = progress == null ? 1 : Math.max(0, Math.min(1, progress[i]));
            if (appear <= 0) {
                continue;
            }
            int x = order[i][0];
            int y = order[i][1];
            int z = order[i][2];
            double eased = 1 - Math.pow(1 - appear, 3);
            double baseX = originX + (x - z) * a;
            double baseY = originY + (x + z) * b - y * blockSize - (1 - eased) * dropHeight;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, appear * 1.6)));
            double light = shine == null ? 0 : shine[i];
            drawBlock(g2, baseX, baseY, a, b, blockSize, light);
        }
        g2.dispose();
    }

    /**
     * Order in which the blocks are placed: from the bottom layer up, and in each layer from the
     * back to the front, so the nearer blocks are drawn over the farther ones.
     *
     * @return {x, y, z} of each block
     */
    static int[][] order(int blocks) {
        int[][] order = new int[blocks * blocks * blocks][];
        int index = 0;
        for (int y = 0; y < blocks; y++) {
            for (int sum = 0; sum <= 2 * (blocks - 1); sum++) {
                for (int x = 0; x < blocks; x++) {
                    int z = sum - x;
                    if (z >= 0 && z < blocks) {
                        order[index++] = new int[]{x, y, z};
                    }
                }
            }
        }
        return order;
    }

    /**
     * One block: the top face and the two side faces of an isometric cube; (x, y) is the
     * lowest corner of the top face.
     */
    private static void drawBlock(Graphics2D g2, double x, double y, double a, double b, double side, double light) {
        Polygon top = polygon(x, y - 2 * b, x + a, y - b, x, y, x - a, y - b);
        Polygon left = polygon(x - a, y - b, x, y, x, y + side, x - a, y - b + side);
        Polygon right = polygon(x, y, x + a, y - b, x + a, y - b + side, x, y + side);
        fill(g2, left, LEFT);
        fill(g2, right, RIGHT);
        fill(g2, top, mix(TOP, new Color(0xFF, 0xD9, 0xB8), light));
    }

    private static void fill(Graphics2D g2, Polygon face, Color color) {
        g2.setColor(color);
        g2.fillPolygon(face);
        g2.setColor(color.darker());
        g2.drawPolygon(face);
    }

    private static Polygon polygon(double... points) {
        Polygon polygon = new Polygon();
        for (int i = 0; i < points.length; i += 2) {
            polygon.addPoint((int) Math.round(points[i]), (int) Math.round(points[i + 1]));
        }
        return polygon;
    }

    private static Color mix(Color from, Color to, double amount) {
        double t = Math.max(0, Math.min(1, amount));
        return new Color((int) (from.getRed() + (to.getRed() - from.getRed()) * t),
                (int) (from.getGreen() + (to.getGreen() - from.getGreen()) * t),
                (int) (from.getBlue() + (to.getBlue() - from.getBlue()) * t));
    }
}
