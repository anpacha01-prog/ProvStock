package ec.edu.espe.provstock.view;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.Icon;

/**
 * Logo of ProvStock: the orange cube of blocks (the same one that builds itself in the splash
 * screen). It is drawn with code, so it looks sharp at any size and needs no image file.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class LogoIcon implements Icon {

    private static final int BLOCKS = 3;

    private final int size;

    public LogoIcon(int size) {
        this.size = size;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        //the cube is about 1.73 blocks wide and 2 blocks high per block of the side
        double blockSize = size / (BLOCKS * 2.0);
        CubeDrawing.paint((Graphics2D) graphics, x + size / 2.0, y + size / 2.0, blockSize, BLOCKS, null, 0, null);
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
