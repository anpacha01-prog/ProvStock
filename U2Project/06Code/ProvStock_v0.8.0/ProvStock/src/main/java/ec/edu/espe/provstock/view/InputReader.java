package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.model.Labeled;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import ec.edu.espe.provstock.utils.Formats;
import ec.edu.espe.provstock.utils.Money;
import java.io.Console;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Reads the data that the user writes in the console. If the user writes
 * something wrong, it asks again so the program does not stop.
 * There is only one loop that reads and asks again (readValid); every read...() method
 * only says how its text is converted and checked.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class InputReader {

    //UI-07, P3: dates are written as dd/mm/aaaa; STRICT rejects days like 31/02/2026
    private static final DateTimeFormatter DATE_INPUT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final String DATE_HELP = "dd/mm/aaaa";

    private final Scanner scanner;

    public InputReader() {
        this.scanner = new Scanner(System.in);
    }

    /**
     * Reads the answers from a text instead of the keyboard. The graphical interface uses it
     * to reuse the reports of ReportMenu with the dates typed in a window (FrmReports).
     */
    public InputReader(Scanner scanner) {
        this.scanner = scanner;
    }

    /**
     * Reads a text that can be empty.
     */
    public String readOptionalText(String message) {
        System.out.print(message);
        if (!scanner.hasNextLine()) {
            //there is nothing more to read (for example, the input was closed)
            System.out.println();
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    /**
     * The only loop that reads and asks again: the converter returns the value or throws an
     * IllegalArgumentException with the message for the user, and then the question is repeated.
     */
    private <T> T readValid(String message, Function<String, T> converter) {
        while (true) {
            String text = readOptionalText(message);
            try {
                return converter.apply(text);
            } catch (IllegalArgumentException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    /**
     * Reads a text that can not be empty.
     */
    public String readText(String message) {
        return readValid(message, InputReader::required);
    }

    /**
     * CC-09, NFR-02: the password is hidden while it is written. Some IDE consoles
     * (for example, NetBeans) have no System.console(); then the password is read
     * as a normal text and the user is warned that it will be visible.
     */
    public String readPassword(String message) {
        Console console = System.console();
        if (!canHideText(console)) {
            return readText(message.replace(": ", " (se verá en esta consola): "));
        }
        while (true) {
            char[] password = console.readPassword("%s", message);
            if (password == null) {
                System.out.println();
                System.exit(0);
            }
            if (password.length > 0) {
                return new String(password);
            }
            System.out.println("  Este dato es obligatorio.");
        }
    }

    /**
     * From Java 22, System.console() is not null in an IDE, so isTerminal() (if it exists)
     * says if the text can really be hidden. With Java 17 to 21, a console means a terminal.
     */
    private static boolean canHideText(Console console) {
        if (console == null) {
            return false;
        }
        try {
            return (Boolean) Console.class.getMethod("isTerminal").invoke(console);
        } catch (NoSuchMethodException e) {
            return true;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    public int readInt(String message) {
        return readValid(message, InputReader::toInt);
    }

    public double readDouble(String message) {
        return readValid(message, InputReader::toDouble);
    }

    /**
     * Reads a number; if the user presses Enter, it returns the default value.
     */
    public double readDouble(String message, double defaultValue) {
        return readValid(message + " [" + defaultValue + "]: ", text -> text.isEmpty() ? defaultValue : toDouble(text));
    }

    public double readPositiveDouble(String message) {
        return readValid(message, text -> positive(toDouble(text)));
    }

    public double readNonNegativeDouble(String message) {
        return readValid(message, text -> nonNegative(toDouble(text)));
    }

    /**
     * D5: reads a quantity for a product. If the unit does not accept decimals, it asks
     * again until the user writes a whole number.
     */
    public double readQuantity(String message, UnitOfMeasure unit, boolean zeroAllowed) {
        return readValid(message, text -> {
            double value = zeroAllowed ? nonNegative(toDouble(text)) : positive(toDouble(text));
            if (!unit.isValidQuantity(value)) {
                throw new IllegalArgumentException("La unidad " + unit.getLabel() + " solo acepta cantidades enteras.");
            }
            return value;
        });
    }

    /**
     * Reads an amount of money with 2 decimals (decision D3). Zero is allowed when the
     * amount can be 0 (for example, the purchase cost of a gift).
     */
    public BigDecimal readMoney(String message, boolean zeroAllowed) {
        return readValid(message, text -> {
            BigDecimal value = toMoney(text);
            if (value.signum() < 0 || (!zeroAllowed && value.signum() == 0)) {
                throw new IllegalArgumentException(zeroAllowed ? "El valor no puede ser negativo."
                        : "El valor debe ser mayor que 0.");
            }
            return value;
        });
    }

    /**
     * Reads an amount of money; if the user presses Enter, it returns the default value.
     */
    public BigDecimal readMoney(String message, BigDecimal defaultValue) {
        return readValid(message + " [" + defaultValue + "]: ", text -> text.isEmpty() ? defaultValue : toMoney(text));
    }

    /**
     * Reads a number with decimals that is not money (for example, a percentage), without rounding it.
     */
    public BigDecimal readDecimal(String message) {
        return readValid(message, InputReader::toDecimal);
    }

    /**
     * Reads a text; if the user presses Enter, it returns the current value.
     */
    public String readTextOrKeep(String message, String currentValue) {
        String text = readOptionalText(message + " [" + (currentValue == null ? "" : currentValue) + "]: ");
        return text.isEmpty() ? currentValue : text;
    }

    /**
     * Reads a date with the format dd/mm/aaaa (UI-07).
     */
    public LocalDate readDate(String message) {
        return readValid(message + " (" + DATE_HELP + "): ", InputReader::toDate);
    }

    /**
     * Reads a date; if the user presses Enter, it returns null (no filter).
     */
    public LocalDate readOptionalDate(String message) {
        return readValid(message + " (" + DATE_HELP + ", Enter para omitir): ",
                text -> text.isEmpty() ? null : toDate(text));
    }

    public boolean readYesNo(String message) {
        return readValid(message + " (s/n): ", InputReader::toYesNo);
    }

    /**
     * Shows a numbered list and returns the chosen value. A value must be chosen.
     */
    public String readOption(String title, String[] options) {
        return options[chooseIndex(title, options, false)];
    }

    /**
     * Shows the labels in Spanish of the fixed values and returns the chosen one (decision D4).
     */
    public <E extends Labeled> E readChoice(String title, E[] options) {
        return options[chooseIndex(title, labels(options), false)];
    }

    /**
     * Like readChoice, but 0 means "all / none" and returns null.
     */
    public <E extends Labeled> E readOptionalChoice(String title, E[] options) {
        int index = chooseIndex(title, labels(options), true);
        return index < 0 ? null : options[index];
    }

    /**
     * @return the position of the chosen option (from 0), or -1 if "all / none" was chosen
     */
    private int chooseIndex(String title, String[] options, boolean noneAllowed) {
        System.out.println(title);
        if (noneAllowed) {
            System.out.println("  0. (Todas / ninguna)");
        }
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + (i + 1) + ". " + options[i]);
        }
        return readValid("Elija una opción: ", text -> {
            int option = toInt(text);
            if (noneAllowed && option == 0) {
                return -1;
            }
            if (option < 1 || option > options.length) {
                throw new IllegalArgumentException("Opción no válida.");
            }
            return option - 1;
        });
    }

    private static String[] labels(Labeled[] options) {
        String[] labels = new String[options.length];
        for (int i = 0; i < options.length; i++) {
            labels[i] = options[i].getLabel();
        }
        return labels;
    }

    // =====================================================================
    // Converters: they return the value or throw IllegalArgumentException with the message
    // =====================================================================
    private static String required(String text) {
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Este dato es obligatorio.");
        }
        return text;
    }

    private static int toInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ingrese un número entero válido.");
        }
    }

    private static double toDouble(String text) {
        try {
            return Double.parseDouble(text.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ingrese un número válido (por ejemplo 12.50).");
        }
    }

    private static BigDecimal toDecimal(String text) {
        try {
            return new BigDecimal(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ingrese un número válido (por ejemplo 12.5).");
        }
    }

    private static BigDecimal toMoney(String text) {
        try {
            return Money.parse(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ingrese un valor válido (por ejemplo 12.50).");
        }
    }

    private static double positive(double value) {
        if (value <= 0) {
            throw new IllegalArgumentException("El valor debe ser mayor que 0.");
        }
        return value;
    }

    private static double nonNegative(double value) {
        if (value < 0) {
            throw new IllegalArgumentException("El valor no puede ser negativo.");
        }
        return value;
    }

    private static LocalDate toDate(String text) {
        try {
            return LocalDate.parse(text, DATE_INPUT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Fecha no válida. Use el formato " + DATE_HELP + ", por ejemplo "
                    + Formats.date(LocalDate.now()) + ".");
        }
    }

    private static boolean toYesNo(String text) {
        String answer = text.toLowerCase();
        if (answer.equals("s") || answer.equals("si") || answer.equals("sí")) {
            return true;
        }
        if (answer.equals("n") || answer.equals("no")) {
            return false;
        }
        throw new IllegalArgumentException("Responda s o n.");
    }
}
