package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Category;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.ProductInfo;
import ec.edu.espe.provstock.model.Role;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Registers, updates, searches and deactivates products (UC-06, UC-07). (RF03)
 * The operations that change data check the permission MANAGE_PRODUCTS (Table 11, D6).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class ProductCatalog {

    private List<Product> products;

    //directed association to AccessManager to check the permissions (note N8, D6)
    private final AccessManager accessManager;
    private IdGenerator idGenerator = IdGenerator.IN_MEMORY;

    public ProductCatalog(AccessManager accessManager) {
        this.accessManager = accessManager;
        products = new ArrayList<>();
    }

    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    /**
     * @throws IllegalArgumentException if the data is not valid or the code already exists (BR-08)
     * @throws SecurityException if the user can not manage products
     */
    public void registerProduct(Product product) {
        accessManager.requirePermission(Role.MANAGE_PRODUCTS);
        if (product == null) {
            throw new IllegalArgumentException("Los datos del producto no son válidos");
        }
        String error = product.findDataError();
        if (!error.isEmpty()) {
            throw new IllegalArgumentException(error);
        }
        checkCodeIsFree(product.getCode());
        product.setId(idGenerator.next("product", IdGenerator.highest(products, Product::getId)));
        products.add(product);
    }

    /**
     * @throws IllegalArgumentException if a product has the code (BR-08); an inactive one can be reactivated
     */
    public void checkCodeIsFree(String code) {
        if (isRegistered(code)) {
            throw new IllegalArgumentException("Ya existe un producto con el código " + code
                    + (findByCode(code).isActive() ? "." : ", pero está inactivo: búsquelo con \"Incluir inactivos\" "
                    + "y use Reactivar."));
        }
    }

    /**
     * UC-07: changes the data of a product. The code and the stock do not change (BR-08, FR-03.3).
     */
    public void updateProduct(Product product, ProductInfo newData) {
        accessManager.requirePermission(Role.MANAGE_PRODUCTS);
        if (!products.contains(product)) {
            throw new IllegalArgumentException("El producto no existe");
        }
        product.update(newData);
    }

    public void deactivateProduct(Product product) {
        accessManager.requirePermission(Role.MANAGE_PRODUCTS);
        if (!products.contains(product)) {
            throw new IllegalArgumentException("El producto no existe");
        }
        product.deactivate();
    }

    /**
     * An inactive product can be sold and bought again, with the same code, stock and history.
     */
    public void reactivateProduct(Product product) {
        accessManager.requirePermission(Role.MANAGE_PRODUCTS);
        if (!products.contains(product)) {
            throw new IllegalArgumentException("El producto no existe");
        }
        product.activate();
    }

    /**
     * @throws NoSuchElementException if no product has that code
     */
    public Product findByCode(String code) {
        for (Product product : products) {
            if (hasCode(product, code)) {
                return product;
            }
        }
        throw new NoSuchElementException("No existe el producto " + code + ".");
    }

    public boolean isRegistered(String code) {
        for (Product product : products) {
            if (hasCode(product, code)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasCode(Product product, String code) {
        return code != null && product.getCode().equalsIgnoreCase(code.trim());
    }

    /**
     * Searches active products by code, name, description or brand.
     * An empty text or a null category means "all".
     */
    public List<Product> search(String text, Category category) {
        String search = text == null ? "" : text.trim().toLowerCase();
        List<Product> result = new ArrayList<>();
        for (Product product : products) {
            if (!product.isActive()) {
                continue;
            }
            if (category != null && product.getCategory() != category) {
                continue;
            }
            String data = (product.getCode() + " " + product.getName() + " " + product.getDescription()
                    + " " + product.getBrand()).toLowerCase();
            if (data.contains(search)) {
                result.add(product);
            }
        }
        return result;
    }

    /**
     * Replaces the products with the ones read from the data files. Their stock starts
     * in 0 and Inventory rebuilds it from the saved movements (N4).
     */
    public void restoreProducts(List<Product> savedProducts) {
        products = new ArrayList<>(savedProducts);
    }

    /**
     * @return all the products, active and inactive (needed to save them in a file)
     */
    public List<Product> getAllProducts() {
        return Collections.unmodifiableList(products);
    }

    public List<Product> getActiveProducts() {
        return search("", null);
    }
}
