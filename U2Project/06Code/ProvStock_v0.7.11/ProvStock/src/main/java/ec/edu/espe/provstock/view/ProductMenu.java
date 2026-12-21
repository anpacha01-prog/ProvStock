package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.Inventory;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.UnitOfMeasure;
import java.math.BigDecimal;

/**
 * UC-06 Search products and UC-07 Manage products. (RF03)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProductMenu {

    private final InputReader input;
    private final ProductCatalog productCatalog;
    private final Inventory inventory;
    private final AccessManager accessManager;
    private final ConsoleHelper console;

    public ProductMenu(AppContext context, ConsoleHelper console) {
        this.input = context.getInput();
        this.productCatalog = context.getProductCatalog();
        this.inventory = context.getInventory();
        this.accessManager = context.getAccessManager();
        this.console = console;
    }

    public void searchProducts() {
        String text = input.readOptionalText("Texto a buscar (código, nombre, marca; Enter para todos): ");
        Category category = input.readOptionalChoice("Categoría:", Category.values());
        console.printProducts(productCatalog.search(text, category));
    }

    public void manageProducts() {
        while (true) {
            int option = console.showMenu("Gestionar productos", "Volver", "Registrar producto",
                    "Actualizar producto", "Desactivar producto", "Listar productos activos", "Reactivar producto");
            switch (option) {
                case 1 -> console.runSafely(this::registerProduct);
                case 2 -> console.runSafely(this::updateProduct);
                case 3 -> console.runSafely(this::deactivateProduct);
                case 4 -> console.printProducts(productCatalog.getActiveProducts());
                case 5 -> console.runSafely(this::reactivateProduct);
                case 0 -> {
                    return;
                }
                default -> console.showInvalidOption();
            }
        }
    }

    private void registerProduct() {
        String code = input.readText("Código: ").toUpperCase();
        //BR-08: the code is checked before asking for the rest of the data
        productCatalog.checkCodeIsFree(code);
        ProductInfo info = readNewProductInfo();
        confirmPrice(info);
        Product product = new Product(0, code, info);
        double initialStock = input.readQuantity("Stock inicial: ", product.getUnitOfMeasure(), true);
        //AS-05, FR-05.4: Inventory registers the product and loads the initial stock with an adjustment
        console.save(() -> inventory.registerProduct(product, initialStock, accessManager.getCurrentUser()));
        System.out.println("Producto registrado con id " + product.getId() + ". Margen de ganancia: "
                + product.getProfitMargin() + " %");
        console.printNewAlerts();
    }

    private ProductInfo readNewProductInfo() {
        String name = input.readText("Nombre: ");
        String description = input.readOptionalText("Descripción (opcional): ");
        Category category = input.readChoice("Categoría:", Category.values());
        String brand = input.readOptionalText("Marca (opcional): ");
        UnitOfMeasure unit = input.readChoice("Unidad de medida:", UnitOfMeasure.values());
        String location = input.readOptionalText("Ubicación en bodega (opcional): ");
        BigDecimal purchaseCost = input.readMoney("Costo de compra: ", true);
        BigDecimal salePrice = input.readMoney("Precio de venta: ", false);
        double minimumStock = input.readNonNegativeDouble("Stock mínimo: ");
        return new ProductInfo(name, category, unit).withDescription(description).withBrand(brand)
                .withLocation(location).withPrices(purchaseCost, salePrice).withMinimumStock(minimumStock);
    }

    private void updateProduct() {
        Product product = console.findProduct();
        System.out.println(console.formatProduct(product));
        System.out.println("Presione Enter para mantener el valor actual.");
        String name = input.readTextOrKeep("Nombre", product.getName());
        String description = input.readTextOrKeep("Descripción", product.getDescription());
        Category category = readCategoryOrKeep(product.getCategory());
        String brand = input.readTextOrKeep("Marca", product.getBrand());
        UnitOfMeasure unit = readUnitOrKeep(product.getUnitOfMeasure());
        String location = input.readTextOrKeep("Ubicación", product.getLocation());
        BigDecimal purchaseCost = input.readMoney("Costo de compra", product.getPurchaseCost());
        BigDecimal salePrice = input.readMoney("Precio de venta", product.getSalePrice());
        double minimumStock = input.readDouble("Stock mínimo", product.getMinimumStock());

        ProductInfo newData = new ProductInfo(name, category, unit).withDescription(description)
                .withBrand(brand).withLocation(location).withPrices(purchaseCost, salePrice)
                .withMinimumStock(minimumStock);
        confirmPrice(newData);
        console.save(() -> productCatalog.updateProduct(product, newData));
        System.out.println("Producto actualizado. Margen de ganancia: " + product.getProfitMargin()
                + " %. (El stock solo cambia con ventas, compras o ajustes.)");
    }

    private Category readCategoryOrKeep(Category category) {
        if (input.readYesNo("¿Cambiar la categoría (actual: " + category.getLabel() + ")?")) {
            return input.readChoice("Categoría:", Category.values());
        }
        return category;
    }

    private UnitOfMeasure readUnitOrKeep(UnitOfMeasure unit) {
        if (input.readYesNo("¿Cambiar la unidad (actual: " + unit.getLabel() + ")?")) {
            return input.readChoice("Unidad de medida:", UnitOfMeasure.values());
        }
        return unit;
    }

    /**
     * A price below the cost is allowed, but the user must confirm it.
     */
    private void confirmPrice(ProductInfo info) {
        if (info.isBelowCost() && !input.readYesNo("El precio de venta es menor que el costo de compra. ¿Guardar?")) {
            throw new IllegalArgumentException("No se guardó el producto.");
        }
    }

    private void reactivateProduct() {
        Product product = console.findProduct();
        console.save(() -> productCatalog.reactivateProduct(product));
        System.out.println("Producto reactivado.");
    }

    private void deactivateProduct() {
        Product product = console.findProduct();
        if (input.readYesNo("¿Desactivar " + product.getName() + "?")) {
            console.save(() -> productCatalog.deactivateProduct(product));
            System.out.println("Producto desactivado.");
        }
    }
}
