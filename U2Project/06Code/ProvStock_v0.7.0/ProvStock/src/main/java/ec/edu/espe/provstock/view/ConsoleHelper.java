package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.persistence.FileManager;
import ec.edu.espe.provstock.utils.Formats;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Behavior shared by all the menus: show a submenu, run an action safely,
 * and find or list products.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ConsoleHelper {

    private final InputReader input;
    private final ProductCatalog productCatalog;
    private final FileManager fileManager;
    private final AccessManager accessManager;

    public ConsoleHelper(AppContext context) {
        this.input = context.getInput();
        this.productCatalog = context.getProductCatalog();
        this.fileManager = context.getFileManager();
        this.accessManager = context.getAccessManager();
    }

    /**
     * Prints a submenu and returns the option chosen by the user.
     */
    public int showMenu(String title, String backLabel, String... options) {
        System.out.println("\n--- " + title + " ---");
        for (int i = 0; i < options.length; i++) {
            System.out.println((i + 1) + ". " + options[i]);
        }
        System.out.println("0. " + backLabel);
        return input.readInt("Elija una opción: ");
    }

    public void showInvalidOption() {
        System.out.println("Opción no válida.");
    }

    /**
     * If an action fails (invalid data, no permission, etc.) the message is shown
     * and the program goes back to the menu. It is used for the actions that only read data.
     */
    public void runSafely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /**
     * CC-14: like runSafely(), and then the JSON files are updated. It is used only for the
     * actions that change data; the data is saved even if the action failed in the middle.
     */
    public void runAndSave(Runnable action) {
        try {
            runSafely(action);
        } finally {
            saveData();
        }
    }

    /**
     * Persistence: writes the current data in the JSON files. The menus call it after an
     * operation that changes data (CC-14).
     */
    public void saveData() {
        try {
            fileManager.saveAll();
        } catch (RuntimeException e) {
            System.out.println("Error al guardar: " + e.getMessage());
        }
    }

    /**
     * @throws java.util.NoSuchElementException if the product does not exist
     */
    public Product findProduct() {
        return productCatalog.findByCode(input.readText("Código del producto: "));
    }

    public void printProducts(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println("No se encontraron productos.");
            return;
        }
        //RF03: the margin uses the purchase cost, so only the roles that manage products see it
        boolean showMargin = accessManager.checkPermission(Role.MANAGE_PRODUCTS);
        System.out.printf("%-10s %-28s %-16s %10s %-6s %9s  %-10s%s%n", "Código", "Nombre", "Categoría", "Stock",
                "Unidad", "Precio", "Ubicación", showMargin ? "  Margen" : "");
        for (Product product : products) {
            System.out.println(formatProduct(product)
                    + (showMargin ? String.format("  %6.2f%%", product.getProfitMargin()) : ""));
        }
        System.out.println("(*) Stock igual o menor al mínimo");
    }

    public String formatProduct(Product product) {
        //UC-06: the list shows the location of the product in the warehouse
        return String.format("%-10s %-28s %-16s %10.2f %-6s %9.2f  %-10s%s", product.getCode(),
                Formats.cut(product.getName(), 28), Formats.cut(product.getCategory().getLabel(), 16),
                product.getCurrentStock(), product.getUnitOfMeasure().getSymbol(), product.getSalePrice(),
                TextFormat.location(product), product.isLowStock() ? " *" : "  ");
    }

    /**
     * UC-06 included by UC-08 and UC-15: if the search finds one product it is used,
     * otherwise the user types the code.
     */
    public Product searchAndChooseProduct(String message) {
        List<Product> found = productCatalog.search(input.readOptionalText(message), null);
        if (found.isEmpty()) {
            throw new NoSuchElementException("No se encontraron productos.");
        }
        printProducts(found);
        return found.size() == 1 ? found.get(0) : findProduct();
    }
}
