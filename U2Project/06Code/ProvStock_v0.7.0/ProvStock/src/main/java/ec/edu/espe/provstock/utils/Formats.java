package ec.edu.espe.provstock.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Support class (CC-03): the date formats and the rule to cut long texts are
 * written only once and are used by the menus and by the CSV reports.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public final class Formats {

    //UI-07: dates are shown as dd/mm/aaaa
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formats() {
        //only static methods
    }

    /**
     * @return the date as dd/mm/aaaa, or "-" if there is no date
     */
    public static String date(LocalDate date) {
        return date == null ? "-" : date.format(DATE);
    }

    /**
     * @return the date and time as dd/mm/aaaa hh:mm, or "-" if there is no date
     */
    public static String dateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME);
    }

    /**
     * Cuts a long text so the columns of a table stay aligned.
     */
    public static String cut(String text, int length) {
        if (text == null) {
            return "";
        }
        return text.length() <= length ? text : text.substring(0, length - 1) + ".";
    }
}
