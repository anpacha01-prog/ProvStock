package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.utils.Formats;
import java.math.BigDecimal;

/**
 * Small formatting rules shared by all the menus. The dates and cut() are in utils.Formats (CC-03).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public final class TextFormat {

    public static final String LINE = "------------------------------------------------------------------";

    private static final String NO_LOCATION = "-";
    private static final int LOCATION_WIDTH = 10;

    private TextFormat() {
        //only static methods
    }

    /**
     * 0.15 -> "15%", 0.125 -> "12.5%" (CC-12, E15: the decimals are not rounded away).
     */
    public static String percent(BigDecimal rate) {
        return rate.movePointRight(2).stripTrailingZeros().toPlainString() + "%";
    }

    /**
     * The location is optional, so "-" is shown when the product has none.
     */
    public static String location(Product product) {
        String location = product.getLocation();
        return location == null || location.isBlank() ? NO_LOCATION : Formats.cut(location, LOCATION_WIDTH);
    }
}
