package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.CsvWriter;
import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventory report with the value of the stock (FR-09.2). (RF09)
 * It only calculates the data; the view and the CSV exporter give it its format (CC-15, D2).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class InventoryReport implements Report {

    private LocalDateTime generatedAt;
    private List<Product> products;

    public InventoryReport(List<Product> products) {
        this.products = new ArrayList<>(products);
    }

    /**
     * Keeps only the active products, ordered by code, and saves the date of generation.
     */
    @Override
    public void generate() {
        List<Product> activeProducts = new ArrayList<>();
        for (Product product : products) {
            if (product.isActive()) {
                activeProducts.add(product);
            }
        }
        activeProducts.sort((a, b) -> a.getCode().compareToIgnoreCase(b.getCode()));
        products = activeProducts;
        generatedAt = LocalDateTime.now();
    }

    public BigDecimal getTotalStockValue() {
        BigDecimal total = BigDecimal.ZERO;
        for (Product product : products) {
            total = total.add(product.getStockValue());
        }
        return Money.round(total);
    }

    public int getLowStockCount() {
        int count = 0;
        for (Product product : products) {
            if (product.isLowStock()) {
                count++;
            }
        }
        return count;
    }

    @Override
    public String toString() {
        return "InventoryReport{" + "generatedAt=" + generatedAt + ", products=" + products.size()
                + ", totalStockValue=" + getTotalStockValue() + '}';
    }

    @Override
    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public List<Product> getProducts() {
        return products;
    }

    @Override
    public String getTitle() {
        return "REPORTE DE INVENTARIO";
    }

    @Override
    public String getFileName() {
        return "reporte_inventario";
    }

    @Override
    public List<String[]> toRows() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Codigo", "Producto", "Categoria", "Unidad", "Ubicacion", "Stock", "Stock minimo",
            "Costo", "Valor", "Stock bajo"});
        for (Product product : getProducts()) {
            rows.add(new String[]{product.getCode(), product.getName(), product.getCategory().getLabel(),
                product.getUnitOfMeasure().getLabel(), product.getLocation(),
                CsvWriter.number(product.getCurrentStock()), CsvWriter.number(product.getMinimumStock()),
                CsvWriter.money(product.getPurchaseCost()), CsvWriter.money(product.getStockValue()),
                product.isLowStock() ? "SI" : "NO"});
        }
        rows.add(new String[0]);
        rows.add(new String[]{"Productos", String.valueOf(getProducts().size())});
        rows.add(new String[]{"Productos con stock bajo", String.valueOf(getLowStockCount())});
        rows.add(new String[]{"Valor total del stock", CsvWriter.money(getTotalStockValue())});
        return rows;
    }
}
