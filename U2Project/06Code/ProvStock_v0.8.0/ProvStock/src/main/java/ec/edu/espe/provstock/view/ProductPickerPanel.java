package ec.edu.espe.provstock.view;

import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.model.Product;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * UC-06 Search products, included in UC-08 (sale) and UC-15 (purchase): a search field
 * and a table with the active products. The window that uses it reads the selected product.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProductPickerPanel extends JPanel {

    private final ProductCatalog productCatalog;
    private final boolean showCost;
    private final List<Product> shownProducts = new ArrayList<>();

    private final JTextField txtSearch;
    private final DefaultTableModel tblProductsModel;
    private final JTable tblProducts;

    /**
     * @param showCost true in a purchase (shows the purchase cost), false in a sale (sale price)
     */
    public ProductPickerPanel(ProductCatalog productCatalog, boolean showCost) {
        super(new BorderLayout(0, 4));
        this.productCatalog = productCatalog;
        this.showCost = showCost;

        txtSearch = new JTextField(20);
        txtSearch.addActionListener(evt -> search());
        JButton btnSearch = SwingSupport.createButton("Buscar");
        btnSearch.addActionListener(evt -> search());
        JPanel pnlSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        pnlSearch.add(new JLabel("Buscar producto (código o nombre):"));
        pnlSearch.add(txtSearch);
        pnlSearch.add(btnSearch);

        tblProductsModel = SwingSupport.createTableModel("Código", "Producto", "Stock", "Unidad",
                showCost ? "Costo" : "Precio");
        tblProducts = SwingSupport.createTable(tblProductsModel);
        SwingSupport.setColumnWidths(tblProducts, 70, 230, 60, 50, 70);
        SwingSupport.alignRight(tblProducts, 2, 4);

        add(pnlSearch, BorderLayout.NORTH);
        add(SwingSupport.scroll(tblProducts, 500, 170), BorderLayout.CENTER);
        search();
    }

    public final void search() {
        List<Product> found = productCatalog.search(txtSearch.getText().trim(), null);
        shownProducts.clear();
        shownProducts.addAll(found);
        tblProductsModel.setRowCount(0);
        for (Product product : found) {
            tblProductsModel.addRow(new Object[]{product.getCode(), product.getName(),
                SwingSupport.number(product.getCurrentStock()), product.getUnitOfMeasure().getSymbol(),
                SwingSupport.money(showCost ? product.getPurchaseCost() : product.getSalePrice())});
        }
    }

    /**
     * @throws IllegalArgumentException if no product is selected
     */
    public Product getSelectedProduct() {
        int row = SwingSupport.selectedModelRow(tblProducts);
        if (row < 0) {
            throw new IllegalArgumentException("Seleccione un producto de la tabla de búsqueda.");
        }
        return shownProducts.get(row);
    }

    public JTable getTable() {
        return tblProducts;
    }
}
