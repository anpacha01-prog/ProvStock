package ec.edu.espe.provstock.model;

import ec.edu.espe.provstock.utils.CsvWriter;
import ec.edu.espe.provstock.utils.Money;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Products without sales in a period (FR-09.5). (RF09)
 * It only calculates the data; the view and the CSV exporter give it its format (CC-15, D2).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class SlowMovingProductsReport implements Report {

    private final Period period;
    private LocalDateTime generatedAt;
    private List<Product> products;
    private List<Sale> sales;

    public SlowMovingProductsReport(Period period, List<Product> products, List<Sale> sales) {
        this.period = period;
        this.products = new ArrayList<>(products);
        this.sales = new ArrayList<>(sales);
    }

    /**
     * Keeps the active products and the sales of the period that were not voided.
     */
    @Override
    public void generate() {
        List<Product> activeProducts = new ArrayList<>();
        for (Product product : products) {
            if (product.isActive()) {
                activeProducts.add(product);
            }
        }
        List<Sale> salesOfPeriod = new ArrayList<>();
        for (Sale sale : sales) {
            if (!sale.isVoided() && period.contains(sale.getDateTime())) {
                salesOfPeriod.add(sale);
            }
        }
        products = activeProducts;
        sales = salesOfPeriod;
        generatedAt = LocalDateTime.now();
    }

    public List<Product> getProductsWithoutSales() {
        List<Product> productsWithoutSales = new ArrayList<>();
        for (Product product : products) {
            if (!wasSold(product)) {
                productsWithoutSales.add(product);
            }
        }
        return productsWithoutSales;
    }

    private boolean wasSold(Product product) {
        for (Sale sale : sales) {
            for (SaleDetail detail : sale.getDetails()) {
                if (detail.getProduct() == product) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Value of the stock that did not move (money stopped in the warehouse).
     */
    public BigDecimal getImmobilizedValue() {
        BigDecimal total = BigDecimal.ZERO;
        for (Product product : getProductsWithoutSales()) {
            total = total.add(product.getStockValue());
        }
        return Money.round(total);
    }

    @Override
    public String toString() {
        return "SlowMovingProductsReport{" + "period=" + period + ", generatedAt=" + generatedAt
                + ", productsWithoutSales=" + getProductsWithoutSales().size() + '}';
    }

    @Override
    public Period getPeriod() {
        return period;
    }

    @Override
    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public List<Product> getProducts() {
        return products;
    }

    public List<Sale> getSales() {
        return sales;
    }

    @Override
    public String getTitle() {
        return "REPORTE DE PRODUCTOS SIN MOVIMIENTO";
    }

    @Override
    public String getFileName() {
        return "reporte_sin_movimiento";
    }

    @Override
    public List<String[]> toRows() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Codigo", "Producto", "Unidad", "Ubicacion", "Stock", "Valor"});
        List<Product> productsWithoutSales = getProductsWithoutSales();
        for (Product product : productsWithoutSales) {
            rows.add(new String[]{product.getCode(), product.getName(), product.getUnitOfMeasure().getLabel(),
                product.getLocation(), CsvWriter.number(product.getCurrentStock()),
                CsvWriter.money(product.getStockValue())});
        }
        rows.add(new String[0]);
        rows.add(new String[]{"Productos sin ventas", String.valueOf(productsWithoutSales.size())});
        rows.add(new String[]{"Valor inmovilizado", CsvWriter.money(getImmobilizedValue())});
        return rows;
    }
}
