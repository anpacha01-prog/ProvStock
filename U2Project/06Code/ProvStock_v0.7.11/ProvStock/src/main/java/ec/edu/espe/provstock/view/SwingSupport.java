package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.model.Labeled;
import ec.edu.espe.provstock.utils.Formats;
import ec.edu.espe.provstock.utils.Money;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.NoSuchElementException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Common parts of the graphical interface: colors, fonts, the title bar of each window,
 * forms with labels, tables, messages and the conversion of the text typed by the user.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public final class SwingSupport {

    public static final String VERSION = "0.7.11";

    // Palette "Braun / Teenage Engineering": stone gray, carbon black and signal orange
    public static final Color BACKGROUND = new Color(0xEA, 0xEA, 0xEA);   //stone gray: background of the windows
    public static final Color SURFACE = Color.WHITE;                      //tables and forms
    public static final Color LINE = new Color(0xC4, 0xC4, 0xC4);         //technical gray: borders, inactive labels
    public static final Color INK = new Color(0x11, 0x11, 0x11);          //carbon black: titles, text, title bars
    public static final Color MUTED = new Color(0x52, 0x52, 0x52);        //secondary text
    public static final Color ACCENT = new Color(0xEA, 0x58, 0x0C);       //signal orange: main buttons, selection
    public static final Color TEAL = new Color(0x0F, 0x76, 0x6E);         //petrol green: charts, database connected
    public static final Color SUCCESS = new Color(0x15, 0x80, 0x3D);      //industrial green: stock available
    public static final Color WARNING = new Color(0xCA, 0x8A, 0x04);      //technical ocher: low stock
    public static final Color DANGER = new Color(0xB9, 0x1C, 0x1C);       //alarm red: out of stock, deactivate
    public static final Color LOW_STOCK_ROW = new Color(0xFB, 0xF1, 0xD9); //light ocher row
    public static final Color DISABLED = new Color(0xDC, 0xDC, 0xDC);      //background of the disabled buttons
    //names used by the windows of version 0.7: the dark color is now carbon black and the strong one orange
    public static final Color PRIMARY = INK;
    public static final Color PRIMARY_LIGHT = ACCENT;

    // Fonts: Space Grotesk (titles), Inter (menus, forms, tables), JetBrains Mono (codes, quantities, prices)
    public static final String TITLE_FAMILY = "Space Grotesk";
    public static final String TEXT_FAMILY = "Inter";
    public static final String MONO_FAMILY = "JetBrains Mono";

    static {
        registerFonts();
    }

    public static final Font TITLE_FONT = new Font(TITLE_FAMILY, Font.BOLD, 20);
    public static final Font SUBTITLE_FONT = new Font(TEXT_FAMILY, Font.PLAIN, 13);
    public static final Font LABEL_FONT = new Font(TEXT_FAMILY, Font.BOLD, 12);
    public static final Font TEXT_FONT = new Font(TEXT_FAMILY, Font.PLAIN, 13);
    public static final Font MONOSPACED_FONT = new Font(MONO_FAMILY, Font.PLAIN, 12);

    private static final int CELL_MARGIN = 6;
    private static final int MAXIMUM_COLUMN_WIDTH = 320;
    private static final int MINIMUM_NAME_WIDTH = 180;

    //UI-07: the dates are written as dd/mm/aaaa
    private static final DateTimeFormatter DATE_INPUT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private SwingSupport() {
    }

    /**
     * The fonts are inside the program (folder resources/fonts), so they look the same on any
     * computer, even if they are not installed. Fonts with the SIL Open Font License.
     */
    private static void registerFonts() {
        java.awt.GraphicsEnvironment environment = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment();
        for (String file : new String[]{"Inter-Regular.ttf", "Inter-Bold.ttf", "SpaceGrotesk-Bold.ttf",
            "JetBrainsMono-Regular.ttf", "JetBrainsMono-Bold.ttf"}) {
            try (java.io.InputStream input = SwingSupport.class.getResourceAsStream("/fonts/" + file)) {
                if (input != null) {
                    environment.registerFont(Font.createFont(Font.TRUETYPE_FONT, input));
                }
            } catch (java.io.IOException | java.awt.FontFormatException e) {
                //if a font can not be read, Java uses its default font
            }
        }
    }

    /**
     * Nimbus look and feel, the same used in class (ContactsBook), with the colors and fonts of
     * the palette.
     */
    public static void setLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            //the default look and feel is used
        }
        UIManager.put("nimbusBase", new Color(0x3A, 0x3A, 0x3A));
        UIManager.put("nimbusBlueGrey", new Color(0xB4, 0xB4, 0xB4));
        UIManager.put("control", BACKGROUND);
        UIManager.put("nimbusLightBackground", SURFACE);
        UIManager.put("nimbusFocus", ACCENT);
        UIManager.put("nimbusSelectionBackground", ACCENT);
        UIManager.put("nimbusSelectedText", Color.WHITE);
        UIManager.put("nimbusOrange", ACCENT);
        UIManager.put("text", INK);
        UIManager.put("nimbusDisabledText", MUTED);
        UIManager.put("info", SURFACE);
        styleMenus();
        UIManager.put("defaultFont", new javax.swing.plaf.FontUIResource(TEXT_FONT));
        UIManager.put("Table.font", new javax.swing.plaf.FontUIResource(TEXT_FAMILY, Font.PLAIN, 12));
        UIManager.put("TableHeader.font", new javax.swing.plaf.FontUIResource(TEXT_FAMILY, Font.BOLD, 12));
    }

    /**
     * The menus of the design: white menu bar and signal orange for the selected menu and option.
     */
    private static void styleMenus() {
        javax.swing.UIDefaults defaults = UIManager.getLookAndFeelDefaults();
        defaults.put("MenuBar[Enabled].backgroundPainter", fill(SURFACE, null));
        defaults.put("PopupMenu[Enabled].backgroundPainter", fill(SURFACE, LINE));
        defaults.put("MenuBar:Menu[Selected].backgroundPainter", fill(ACCENT, null));
        defaults.put("MenuBar:Menu[Selected].textForeground", Color.WHITE);
        defaults.put("MenuItem[MouseOver].backgroundPainter", fill(ACCENT, null));
        defaults.put("MenuItem[MouseOver].textForeground", Color.WHITE);
        defaults.put("MenuItem:MenuItemAccelerator[MouseOver].textForeground", Color.WHITE);
    }

    private static javax.swing.Painter<JComponent> fill(Color color, Color border) {
        return (graphics, component, width, height) -> {
            graphics.setColor(color);
            graphics.fillRect(0, 0, width, height);
            if (border != null) {
                graphics.setColor(border);
                graphics.drawRect(0, 0, width - 1, height - 1);
            }
        };
    }

    /**
     * Before the rows of a table are loaded again: no row selected and no "last row" remembered,
     * so the sorter of the table does not point to a row that no longer exists.
     */
    public static void clearSelection(JTable table) {
        ListSelectionModel selection = table.getSelectionModel();
        selection.clearSelection();
        selection.setAnchorSelectionIndex(-1);
        selection.setLeadSelectionIndex(-1);
    }

    /**
     * Flat buttons, in the style of the palette: the buttons with their own color in the GUI
     * Builder (orange or red) are filled with that color; the others are white with a gray
     * border. Each window calls it after initComponents(); the Design view keeps the Nimbus look.
     */
    public static void applyStyle(java.awt.Container root) {
        for (Component component : root.getComponents()) {
            if (component instanceof JButton) {
                styleButton((JButton) component);
            }
            if (component instanceof java.awt.Container) {
                applyStyle((java.awt.Container) component);
            }
        }
    }

    private static void styleButton(JButton button) {
        Color background = button.getBackground();
        boolean ownColor = background != null && !(background instanceof javax.swing.plaf.UIResource);
        Color fill = ownColor ? background : SURFACE;
        Color border = fill.equals(Color.WHITE) ? LINE : fill;
        Color hover = ownColor && !fill.equals(Color.WHITE) ? fill.darker() : new Color(0xF2, 0xF2, 0xF2);
        if (!ownColor) {
            button.setForeground(INK);
        }
        Color textColor = button.getForeground();
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBackground(fill);
        javax.swing.border.Border enabledBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border), BorderFactory.createEmptyBorder(3, 10, 3, 10));
        javax.swing.border.Border disabledBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(3, 10, 3, 10));
        //a disabled button can also be read: dark gray text on light gray
        Runnable showState = () -> {
            button.setBackground(button.isEnabled() ? fill : DISABLED);
            button.setForeground(button.isEnabled() ? textColor : MUTED);
            button.setBorder(button.isEnabled() ? enabledBorder : disabledBorder);
        };
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                if (button.isEnabled()) {
                    button.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                showState.run();
            }
        });
        button.addPropertyChangeListener("enabled", evt -> showState.run());
        showState.run();
    }

    // =====================================================================
    // Panels
    // =====================================================================
    /**
     * Blue bar with the title of the window and a short description.
     */
    public static JPanel createHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, ACCENT),
                BorderFactory.createEmptyBorder(12, 18, 10, 18)));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(TITLE_FONT);
        lblTitle.setForeground(Color.WHITE);
        header.add(lblTitle, BorderLayout.NORTH);
        if (subtitle != null) {
            JLabel lblSubtitle = new JLabel(subtitle);
            lblSubtitle.setFont(SUBTITLE_FONT);
            lblSubtitle.setForeground(new Color(210, 222, 238));
            header.add(lblSubtitle, BorderLayout.SOUTH);
        }
        return header;
    }

    /**
     * Panel with a titled border, used to group the fields of a form.
     */
    public static JPanel createSection(String title) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(PRIMARY_LIGHT), title),
                BorderFactory.createEmptyBorder(4, 8, 8, 8)));
        return panel;
    }

    /**
     * Adds a row "label: field" to a panel that uses GridBagLayout.
     */
    public static void addRow(JPanel panel, int row, String label, JComponent field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.LINE_START;
        labelConstraints.insets = new Insets(4, 2, 4, 10);
        JLabel lbl = new JLabel(label);
        lbl.setFont(LABEL_FONT);
        lbl.setForeground(PRIMARY);
        panel.add(lbl, labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(4, 2, 4, 2);
        panel.add(field, fieldConstraints);
    }

    /**
     * Empty space at the end of a form, so the fields stay at the top.
     */
    public static void addFiller(JPanel panel, int row) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weighty = 1;
        panel.add(new JLabel(), constraints);
    }

    public static JPanel createButtonBar(JButton... buttons) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        for (JButton button : buttons) {
            bar.add(button);
        }
        return bar;
    }

    public static JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        return button;
    }

    /**
     * Main button of a window (Guardar, Ingresar, Confirmar...).
     */
    public static JButton createPrimaryButton(String text) {
        JButton button = createButton(text);
        button.setBackground(PRIMARY_LIGHT);
        button.setForeground(Color.WHITE);
        button.setFont(button.getFont().deriveFont(Font.BOLD));
        return button;
    }

    public static JButton createDangerButton(String text) {
        JButton button = createButton(text);
        button.setBackground(DANGER);
        button.setForeground(Color.WHITE);
        return button;
    }

    // =====================================================================
    // Tables
    // =====================================================================
    /**
     * Model of a table that the user can only read (the data is changed with the form).
     */
    public static DefaultTableModel createTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(LABEL_FONT);
        return table;
    }

    public static JScrollPane scroll(Component component, int width, int height) {
        JScrollPane scrollPane = new JScrollPane(component);
        scrollPane.setPreferredSize(new Dimension(width, height));
        return scrollPane;
    }

    /**
     * Aligns the numbers of a column to the right.
     */
    public static void alignRight(JTable table, int... columns) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setHorizontalAlignment(JLabel.RIGHT);
        for (int column : columns) {
            table.getColumnModel().getColumn(column).setCellRenderer(renderer);
        }
    }

    /**
     * First width of each column of the model. After that, every time that the rows change, the
     * columns grow so that no title and no value is cut (see fitColumns()).
     */
    public static void setColumnWidths(JTable table, int... widths) {
        Runnable fit = () -> fitColumns(table, widths);
        //a search adds thousands of rows one by one: the columns are measured only once, at the end
        boolean[] waiting = {false};
        table.getModel().addTableModelListener(evt -> {
            if (!waiting[0]) {
                waiting[0] = true;
                javax.swing.SwingUtilities.invokeLater(() -> {
                    waiting[0] = false;
                    fit.run();
                });
            }
        });
        showCutValues(table);
        table.addHierarchyListener(evt -> {
            if ((evt.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                fit.run();
            }
        });
        fit.run();
    }

    /**
     * A value that does not fit in its column is shown complete when the mouse is over it.
     */
    private static void showCutValues(JTable table) {
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent evt) {
                int row = table.rowAtPoint(evt.getPoint());
                int column = table.columnAtPoint(evt.getPoint());
                String text = null;
                if (row >= 0 && column >= 0 && table.getValueAt(row, column) != null) {
                    Component cell = table.prepareRenderer(table.getCellRenderer(row, column), row, column);
                    if (cell.getPreferredSize().width > table.getColumnModel().getColumn(column).getWidth()) {
                        text = table.getValueAt(row, column).toString();
                    }
                }
                table.setToolTipText(text);
            }
        });
    }

    /**
     * Each column has at least the width of its title and its longest value. If all of them do
     * not fit in the window, the widest one (the name) gives some space, so the prices and the
     * states are always visible; if that is not enough, the table gets a horizontal scroll bar.
     */
    private static void fitColumns(JTable table, int... widths) {
        int total = 0;
        javax.swing.table.TableColumn widest = null;
        for (int i = 0; i < table.getColumnCount(); i++) {
            javax.swing.table.TableColumn column = table.getColumnModel().getColumn(i);
            Component title = table.getTableHeader().getDefaultRenderer().getTableCellRendererComponent(table,
                    column.getHeaderValue(), false, false, -1, i);
            int titleWidth = title.getPreferredSize().width + CELL_MARGIN;
            int needed = titleWidth;
            for (int row = 0; row < table.getRowCount(); row++) {
                Component cell = table.prepareRenderer(table.getCellRenderer(row, i), row, i);
                needed = Math.max(needed, Math.min(cell.getPreferredSize().width + CELL_MARGIN, MAXIMUM_COLUMN_WIDTH));
            }
            column.setMinWidth(titleWidth);
            int first = column.getModelIndex() < widths.length ? widths[column.getModelIndex()] : 0;
            column.setPreferredWidth(table.getRowCount() == 0 ? Math.max(first, needed) : needed);
            total += needed;
            if (widest == null || needed > widest.getPreferredWidth()) {
                widest = column;
            }
        }
        int available = table.getParent() == null ? 0 : table.getParent().getWidth();
        if (widest != null && available > 0 && total > available) {
            int width = widest.getPreferredWidth();
            int smaller = Math.min(width, Math.max(MINIMUM_NAME_WIDTH, width - (total - available)));
            widest.setPreferredWidth(smaller);
            total -= width - smaller;
        }
        table.setAutoResizeMode(available > 0 && total > available ? JTable.AUTO_RESIZE_OFF
                : JTable.AUTO_RESIZE_ALL_COLUMNS);
    }

    /**
     * The row of the model that the user selected (the table can be sorted), or -1.
     */
    public static int selectedModelRow(JTable table) {
        int row = table.getSelectedRow();
        return row < 0 ? -1 : table.convertRowIndexToModel(row);
    }

    // =====================================================================
    // Messages and actions
    // =====================================================================
    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "ProvStock", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "ProvStock - Error", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "ProvStock - Confirmar",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /**
     * Runs an action of the user. The errors that the program expects (invalid data, no permission,
     * a record that does not exist) are shown in a message, the same as ConsoleHelper.runSafely().
     *
     * @return true if the action finished without errors
     */
    public static boolean runSafely(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (IllegalArgumentException | IllegalStateException | SecurityException
                | NoSuchElementException e) {
            showError(parent, e.getMessage());
        } catch (UncheckedIOException e) {
            showError(parent, e.getMessage());
        } catch (RuntimeException e) {
            showError(parent, "Error inesperado (" + e.getClass().getSimpleName() + "): " + e.getMessage());
        }
        return false;
    }

    /**
     * Runs an action that changes data and saves it. If it could not be saved, the error is
     * shown and the change is undone, so the window must not say that it was made.
     *
     * @return true only if the change was made and saved
     */
    public static boolean runAndSave(Component parent, AppContext context, Runnable action) {
        return runSafely(parent, () -> context.getFileManager().runAndSave(action));
    }

    /**
     * Saves the current data, for example before closing the program.
     */
    public static boolean saveData(Component parent, AppContext context) {
        return runSafely(parent, () -> context.getFileManager().saveAll());
    }

    // =====================================================================
    // Conversion of the text typed by the user
    // =====================================================================
    public static String required(String text, String field) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("El campo \"" + field + "\" es obligatorio.");
        }
        return value;
    }

    public static String optional(String text) {
        return text == null ? "" : text.trim();
    }

    public static double toDouble(String text, String field) {
        try {
            //BigDecimal only accepts digits; Double.parseDouble() also accepts "NaN" and "Infinity"
            double value = new BigDecimal(required(text, field).replace(',', '.')).doubleValue();
            if (Double.isInfinite(value)) {
                throw new NumberFormatException(text);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + field + "\" debe ser un número (por ejemplo 12.50).");
        }
    }

    public static double toNonNegative(String text, String field) {
        double value = toDouble(text, field);
        if (value < 0) {
            throw new IllegalArgumentException("\"" + field + "\" no puede ser negativo.");
        }
        return value;
    }

    public static BigDecimal toMoney(String text, String field, boolean zeroAllowed) {
        BigDecimal value;
        try {
            value = Money.parse(required(text, field));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + field + "\" debe ser un valor válido (por ejemplo 12.50).");
        }
        if (value.signum() < 0 || (!zeroAllowed && value.signum() == 0)) {
            throw new IllegalArgumentException("\"" + field + "\" debe ser " + (zeroAllowed ? "0 o mayor." : "mayor que 0."));
        }
        return value;
    }

    /**
     * @return the date, or null if the text is empty (no filter)
     */
    public static LocalDate toOptionalDate(String text, String field) {
        String value = optional(text);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(value, DATE_INPUT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("\"" + field + "\": use el formato dd/mm/aaaa, por ejemplo "
                    + Formats.date(LocalDate.now()) + ".");
        }
    }

    public static LocalDate toDate(String text, String field) {
        LocalDate date = toOptionalDate(text, field);
        if (date == null) {
            throw new IllegalArgumentException("El campo \"" + field + "\" es obligatorio.");
        }
        return date;
    }

    public static String money(BigDecimal amount) {
        return amount == null ? "" : String.format("$ %,.2f", amount);
    }

    public static String number(double value) {
        return value == Math.rint(value) ? String.format("%.0f", value) : String.format("%.2f", value);
    }

    /**
     * Text shown in the combo boxes for the enums of the model (Categoría, Unidad, Forma de pago).
     */
    public static String label(Object value) {
        return value instanceof Labeled labeled ? labeled.getLabel() : String.valueOf(value);
    }

    /**
     * Combo box that shows the label in Spanish of each value (NFR-03), for example "Iluminación".
     * A null value is shown with the text of emptyText (for example "Todas").
     */
    public static <T> javax.swing.JComboBox<T> createCombo(T[] values, String emptyText) {
        javax.swing.JComboBox<T> combo = new javax.swing.JComboBox<>();
        fillCombo(combo, values, emptyText);
        return combo;
    }

    /**
     * Fills a combo box drawn in the GUI Builder (JFrame Form) with the values and their labels.
     */
    public static <T> void fillCombo(javax.swing.JComboBox<T> combo, T[] values, String emptyText) {
        combo.removeAllItems();
        if (emptyText != null) {
            combo.addItem(null);
        }
        for (T value : values) {
            combo.addItem(value);
        }
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                String text = value == null ? (emptyText == null ? "" : emptyText) : label(value);
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
    }

    @SuppressWarnings("unchecked")
    public static <T> T selected(javax.swing.JComboBox<T> combo) {
        return (T) combo.getSelectedItem();
    }
}
