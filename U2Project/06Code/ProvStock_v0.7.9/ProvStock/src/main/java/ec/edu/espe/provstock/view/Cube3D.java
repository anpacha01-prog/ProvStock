package ec.edu.espe.provstock.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The cube of blocks of ProvStock, drawn in 3D with Java2D only (no libraries). Every block is a
 * small cube: its 8 corners are rotated in 3D and projected on the screen (isometric view); the
 * blocks are painted from the back to the front, so the near ones cover the far ones.
 * A layer of blocks can turn 90 degrees like a Rubik's cube (Twist).
 * It is used by the splash screen (5 x 5 x 5), the logo of the login (5 x 5 x 5) and the main
 * window (3 x 3 x 3).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public final class Cube3D {

    private static final double YAW = Math.PI / 4;
    private static final double PITCH = 0.6155;   //about 35.26 degrees: isometric view
    private static final double COS_YAW = Math.cos(YAW);
    private static final double SIN_YAW = Math.sin(YAW);
    private static final double COS_PITCH = Math.cos(PITCH);
    private static final double SIN_PITCH = Math.sin(PITCH);
    private static final double[] LIGHT = {0.214, 0.856, 0.471};   //from the top and a little from the left
    private static final double HALF = 0.46;                        //half of a block; the rest is the gap

    //corners of a block: bit 0 = x, bit 1 = y, bit 2 = z
    private static final int[][] FACES = {{1, 3, 7, 5}, {2, 6, 7, 3}, {4, 5, 7, 6}, {0, 4, 6, 2}, {0, 1, 5, 4},
        {0, 2, 3, 1}};
    private static final double[][] NORMALS = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}, {-1, 0, 0}, {0, -1, 0}, {0, 0, -1}};

    public static final Color ORANGE = SwingSupport.ACCENT;
    public static final Color INK = SwingSupport.INK;
    public static final Color TEAL = SwingSupport.TEAL;

    /**
     * A lighter petrol green, so the blocks of the core are seen one by one.
     */
    private static final Color TEAL_LIGHT = new Color(0x13, 0x8F, 0x86);

    private final int size;
    private final List<Block> blocks = new ArrayList<>();

    private Cube3D(int size, ColorRule rule) {
        this.size = size;
        int half = size / 2;
        for (int y = -half; y <= half; y++) {
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    Color color = rule.colorOf(x, y, z);
                    if (color != null) {
                        blocks.add(new Block(x, y, z, color));
                    }
                }
            }
        }
    }

    /**
     * The logo: 5 x 5 x 5 orange blocks on a black base. A corner of 2 x 2 x 2 blocks is cut out
     * and shows a core of petrol green blocks, as if the cube had been carved.
     */
    public static Cube3D logo() {
        return new Cube3D(5, (x, y, z) -> carvedColor(5, x, y, z));
    }

    /**
     * The cube of the main window: the same design with 3 x 3 x 3 blocks, like a Rubik's cube.
     */
    public static Cube3D mainCube() {
        return new Cube3D(3, (x, y, z) -> carvedColor(3, x, y, z));
    }

    /**
     * @return the color of the block, or null if there is no block (the carved corner)
     */
    private static Color carvedColor(int size, int x, int y, int z) {
        if (x >= 1 && y >= 1 && z >= 1) {
            return null;
        }
        if (x >= 0 && y >= 0 && z >= 0) {
            return (x + y + z) % 2 == 0 ? TEAL : TEAL_LIGHT;
        }
        if (y == -size / 2) {
            return INK;
        }
        return ORANGE;
    }

    // =====================================================================
    // Twists (like a Rubik's cube)
    // =====================================================================
    /**
     * Turns the layer whose coordinate "axis" (0 = x, 1 = y, 2 = z) is "slice" by 90 degrees.
     */
    public void apply(Twist twist) {
        for (Block block : blocks) {
            if (block.isIn(twist)) {
                double[] turned = rotate(block.toArray(), twist.axis(), twist.direction() * Math.PI / 2);
                block.moveTo(turned);
            }
        }
    }

    /**
     * Mixes the cube with the inverse of the twists, so that doing the twists in order solves it
     * again. The mixed position is saved as the start position of each block (order of the fall).
     */
    public void scramble(Twist... twists) {
        for (int i = twists.length - 1; i >= 0; i--) {
            apply(twists[i].inverse());
        }
        for (Block block : blocks) {
            block.saveStart();
        }
    }

    // =====================================================================
    // Drawing
    // =====================================================================
    /**
     * @param centerX center of the cube on the screen
     * @param scale pixels of one block
     * @param moving layer that is turning now (null if none)
     * @param angle angle of that layer, in radians
     * @param state where each block is (null: all in their place)
     * @param shine light over each block, 0 to 1 (null: no light)
     */
    public void paint(Graphics2D graphics, double centerX, double centerY, double scale, Twist moving, double angle,
            BlockState state, Shine shine) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new BasicStroke(0.6f));
        List<DrawnBlock> drawn = new ArrayList<>();
        for (Block block : blocks) {
            double drop = 0;
            double squash = 1;
            if (state != null) {
                double[] place = state.of(block);
                if (place == null) {
                    continue;
                }
                drop = place[0];
                squash = place[1];
            }
            boolean turning = moving != null && block.isIn(moving);
            double[] center = {block.x, block.y + drop - (1 - squash) * HALF, block.z};
            double[][] corners = new double[8][];
            for (int i = 0; i < 8; i++) {
                double[] corner = {center[0] + ((i & 1) != 0 ? HALF : -HALF),
                    center[1] + ((i & 2) != 0 ? HALF : -HALF) * squash, center[2] + ((i & 4) != 0 ? HALF : -HALF)};
                if (turning) {
                    corner = rotate(corner, moving.axis(), angle);
                }
                double[] point = project(corner);
                corners[i] = new double[]{centerX + point[0] * scale, centerY - point[1] * scale};
            }
            double depth = project(turning ? rotate(center, moving.axis(), angle) : center)[2];
            drawn.add(new DrawnBlock(block, corners, depth, turning ? moving.axis() : -1, turning ? angle : 0,
                    shine == null ? 0 : shine.of(block)));
        }
        drawn.sort(Comparator.comparingDouble(DrawnBlock::depth));
        for (DrawnBlock item : drawn) {
            paintBlock(g2, item);
        }
        g2.dispose();
    }

    private void paintBlock(Graphics2D g2, DrawnBlock item) {
        for (int face = 0; face < FACES.length; face++) {
            double[] normal = NORMALS[face];
            if (item.axis() >= 0) {
                normal = rotate(normal, item.axis(), item.angle());
            }
            if (project(normal)[2] <= 0.001) {
                continue;   //the face looks to the back: it is not seen
            }
            double light = Math.max(0, normal[0] * LIGHT[0] + normal[1] * LIGHT[1] + normal[2] * LIGHT[2]);
            Color color = shade(item.block().color, (0.62 + 0.38 * light) / 0.8, item.shine());
            Path2D.Double path = new Path2D.Double();
            int[] corners = FACES[face];
            path.moveTo(item.corners()[corners[0]][0], item.corners()[corners[0]][1]);
            for (int i = 1; i < corners.length; i++) {
                path.lineTo(item.corners()[corners[i]][0], item.corners()[corners[i]][1]);
            }
            path.closePath();
            g2.setColor(color);
            g2.fill(path);
            g2.draw(path);
        }
    }

    /**
     * Soft shadow under the cube (a flat square on the floor).
     */
    public void paintShadow(Graphics2D graphics, double centerX, double centerY, double scale, double spread,
            double alpha) {
        if (alpha <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double half = size / 2.0;
        int[][] signs = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < signs.length; i++) {
            double[] point = project(new double[]{signs[i][0] * half * spread, -half - 0.05, signs[i][1] * half * spread});
            double x = centerX + point[0] * scale;
            double y = centerY - point[1] * scale;
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        g2.setColor(new Color(17, 17, 17, (int) Math.round(Math.min(1, alpha) * 255)));
        g2.fill(path);
        g2.dispose();
    }

    /**
     * Pixels of one block so that the whole cube fits in a square of the given side.
     */
    public static double scaleFor(int blocksPerSide, double pixels) {
        return pixels / (blocksPerSide * 1.72);
    }

    /**
     * Movement that passes the end a little and comes back: the "clac" of a Rubik's cube.
     */
    public static double snap(double t) {
        double x = Math.max(0, Math.min(1, t)) - 1;
        return 1 + 2.25 * x * x * x + 1.25 * x * x;
    }

    /**
     * Movement that starts and ends slowly.
     */
    public static double smooth(double t) {
        double x = Math.max(0, Math.min(1, t));
        return x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
    }

    /**
     * Diagonal light that crosses the cube; wave goes from -1 to 1.
     */
    public Shine lightWave(double wave) {
        double position = wave * (size + 2);
        return block -> Math.max(0, 1 - Math.abs(block.x + block.y + block.z - position) / 1.5) * 0.42;
    }

    private static Color shade(Color base, double factor, double shine) {
        int red = mix(base.getRed(), factor, shine);
        int green = mix(base.getGreen(), factor, shine);
        int blue = mix(base.getBlue(), factor, shine);
        return new Color(red, green, blue);
    }

    private static int mix(int value, double factor, double shine) {
        double lit = Math.min(255, value * factor);
        return (int) Math.round(lit + (255 - lit) * shine);
    }

    private static double[] project(double[] v) {
        double x1 = v[0] * COS_YAW - v[2] * SIN_YAW;
        double z1 = v[0] * SIN_YAW + v[2] * COS_YAW;
        return new double[]{x1, v[1] * COS_PITCH - z1 * SIN_PITCH, v[1] * SIN_PITCH + z1 * COS_PITCH};
    }

    private static double[] rotate(double[] v, int axis, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        switch (axis) {
            case 0:
                return new double[]{v[0], v[1] * cos - v[2] * sin, v[1] * sin + v[2] * cos};
            case 1:
                return new double[]{v[2] * sin + v[0] * cos, v[1], v[2] * cos - v[0] * sin};
            default:
                return new double[]{v[0] * cos - v[1] * sin, v[0] * sin + v[1] * cos, v[2]};
        }
    }

    public int getSize() {
        return size;
    }

    public List<Block> getBlocks() {
        return blocks;
    }

    // =====================================================================
    // Small types
    // =====================================================================
    /**
     * A turn of 90 degrees of one layer. axis: 0 = x, 1 = y, 2 = z; direction: 1 or -1.
     */
    public record Twist(int axis, int slice, int direction) {

        public Twist inverse() {
            return new Twist(axis, slice, -direction);
        }
    }

    /**
     * Where a block is while it falls: {height over its place, squash (1 = normal)}, or null if
     * the block is not shown yet.
     */
    @FunctionalInterface
    public interface BlockState {

        double[] of(Block block);
    }

    /**
     * Light over a block: 0 (none) to 1 (white).
     */
    @FunctionalInterface
    public interface Shine {

        double of(Block block);
    }

    @FunctionalInterface
    private interface ColorRule {

        /**
         * @return null if there is no block in that place
         */
        Color colorOf(int x, int y, int z);
    }

    private record DrawnBlock(Block block, double[][] corners, double depth, int axis, double angle, double shine) {
    }

    /**
     * One block of the cube: where it is now, where it started (before the twists) and its color.
     */
    public static final class Block {

        private int x;
        private int y;
        private int z;
        private int startX;
        private int startY;
        private int startZ;
        private final Color color;

        private Block(int x, int y, int z, Color color) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.color = color;
            saveStart();
        }

        private boolean isIn(Twist twist) {
            int coordinate = twist.axis() == 0 ? x : twist.axis() == 1 ? y : z;
            return coordinate == twist.slice();
        }

        private double[] toArray() {
            return new double[]{x, y, z};
        }

        private void moveTo(double[] position) {
            x = (int) Math.round(position[0]);
            y = (int) Math.round(position[1]);
            z = (int) Math.round(position[2]);
        }

        private void saveStart() {
            startX = x;
            startY = y;
            startZ = z;
        }

        public int getX() {
            return x;
        }

        public int getY() {
            return y;
        }

        public int getZ() {
            return z;
        }

        public int getStartX() {
            return startX;
        }

        public int getStartY() {
            return startY;
        }

        public int getStartZ() {
            return startZ;
        }

        public Color getColor() {
            return color;
        }
    }
}
