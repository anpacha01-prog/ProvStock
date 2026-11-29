package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.Inventory;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.controller.StockMonitor;
import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.StockMovement;
import ec.edu.espe.provstock.utils.Formats;
import java.util.List;

/**
 * UC-12 View inventory, UC-13 Adjust stock and UC-18 Receive stock alerts. (RF05, RF08)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class InventoryMenu {

    private final InputReader input;
    private final Inventory inventory;
    private final ProductCatalog productCatalog;
    private final StockMonitor stockMonitor;
    private final AccessManager accessManager;
    private final ConsoleHelper console;

    public InventoryMenu(AppContext context, ConsoleHelper console) {
        this.input = context.getInput();
        this.inventory = context.getInventory();
        this.productCatalog = context.getProductCatalog();
        this.stockMonitor = context.getStockMonitor();
        this.accessManager = context.getAccessManager();
        this.console = console;
    }

    public void viewInventory() {
        //UC-12 2a: the list can be filtered by name or category
        String text = input.readOptionalText("Filtrar por código o nombre (Enter para todos): ");
        Category category = input.readOptionalChoice("Categoría:", Category.values());
        if (text.isEmpty() && category == null) {
            console.printProducts(inventory.getStockOverview());
        } else {
            console.printProducts(productCatalog.search(text, category));
        }
        String code = input.readOptionalText("Código para ver sus movimientos (Enter para volver): ");
        if (code.isEmpty()) {
            return;
        }
        printMovements(productCatalog.findByCode(code));
    }

    private void printMovements(Product product) {
        List<StockMovement> movements = inventory.getMovementsByProduct(product);
        System.out.println("Movimientos de " + product.getName() + ":");
        System.out.printf("%-4s %-17s %-14s %10s %-12s %s%n", "Id", "Fecha", "Tipo", "Cantidad", "Usuario",
                "Referencia");
        for (StockMovement movement : movements) {
            System.out.printf("%-4d %-17s %-14s %+10.2f %-12s %s%n", movement.getId(),
                    Formats.dateTime(movement.getDateTime()), movement.getType().getLabel(), movement.getQuantity(),
                    movement.getUser().getUsername(), reference(movement));
        }
        System.out.println("Stock actual: " + product.getCurrentStock() + " " + product.getUnitOfMeasure().getSymbol());
    }

    /**
     * The sale or purchase that caused the movement, or the reason of an adjustment.
     */
    private String reference(StockMovement movement) {
        if (movement.getSale() != null) {
            return "Venta Nº " + movement.getSale().getNumber();
        }
        if (movement.getPurchase() != null) {
            return "Compra Nº " + movement.getPurchase().getNumber();
        }
        return movement.getReason();
    }

    public void adjustStock() {
        Product product = console.findProduct();
        System.out.println("Stock actual de " + product.getName() + ": " + product.getCurrentStock());
        double quantity = input.readDouble("Cantidad a ajustar (positiva suma, negativa resta): ");
        String reason = input.readText("Motivo del ajuste: ");
        inventory.adjustStock(product, quantity, reason, accessManager.getCurrentUser());
        console.saveData();
        System.out.println("Stock ajustado. Nuevo stock: " + product.getCurrentStock());
        if (stockMonitor.checkProduct(product)) {
            System.out.println("Aviso: el producto quedó con stock bajo.");
        }
    }

    public void stockAlerts() {
        List<Product> products = stockMonitor.getLowStockProducts();
        if (products.isEmpty()) {
            System.out.println("No hay alertas: todos los productos están sobre su stock mínimo.");
            return;
        }
        System.out.println("Productos con stock igual o menor al mínimo (" + stockMonitor.countAlerts() + "):");
        //UC-18: each alert shows the current stock, the minimum stock, the location and (RF08) the suggested order
        System.out.printf("%-10s %-26s %9s %9s %-5s %-10s %9s %10s%n", "Código", "Producto", "Stock", "Mínimo",
                "Unid.", "Ubicación", "Pedir", "Costo est.");
        for (Product product : products) {
            System.out.printf("%-10s %-26s %9.2f %9.2f %-5s %-10s %9.2f %10.2f%n", product.getCode(),
                    Formats.cut(product.getName(), 26), product.getCurrentStock(), product.getMinimumStock(),
                    product.getUnitOfMeasure().getSymbol(), TextFormat.location(product),
                    product.getSuggestedOrderQuantity(), product.getEstimatedOrderCost());
        }
        System.out.printf("Costo estimado de todo el pedido sugerido: $%.2f%n",
                stockMonitor.getTotalEstimatedOrderCost());
        System.out.println("(Cantidad sugerida = 2 x stock mínimo - stock actual)");
    }
}
