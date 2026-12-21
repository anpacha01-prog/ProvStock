package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Purchase;
import ec.edu.espe.provstock.model.PurchaseDetail;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Supplier;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Manages suppliers and registers purchases (UC-14, UC-15). (RF06)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class PurchasingManager {

    private List<Supplier> suppliers;
    private List<Purchase> purchases;
    private IdGenerator idGenerator = IdGenerator.IN_MEMORY;

    //directed associations to other control classes (note N8 of the UML Design Specification)
    private final Inventory inventory;
    private final AccessManager accessManager;

    public PurchasingManager(Inventory inventory, AccessManager accessManager) {
        this.suppliers = new ArrayList<>();
        this.purchases = new ArrayList<>();
        this.inventory = inventory;
        this.accessManager = accessManager;
    }

    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    /**
     * @throws IllegalArgumentException if the data is not valid or the RUC already exists (BR-08)
     */
    public void registerSupplier(Supplier supplier) {
        accessManager.requirePermission(Role.MANAGE_SUPPLIERS);
        if (supplier == null) {
            throw new IllegalArgumentException("Los datos del proveedor no son válidos");
        }
        String error = supplier.findDataError();
        if (!error.isEmpty()) {
            throw new IllegalArgumentException(error);
        }
        if (isRegistered(supplier.getRuc())) {
            throw new IllegalArgumentException("Ya existe un proveedor con el RUC " + supplier.getRuc()
                    + (findByRuc(supplier.getRuc()).isActive() ? "." : ", pero está inactivo: búsquelo con "
                    + "\"Incluir inactivos\" y use Reactivar."));
        }
        supplier.setId(idGenerator.next("supplier", IdGenerator.highest(suppliers, Supplier::getId)));
        suppliers.add(supplier);
    }

    public void updateSupplier(Supplier supplier) {
        accessManager.requirePermission(Role.MANAGE_SUPPLIERS);
        if (!suppliers.contains(supplier)) {
            throw new IllegalArgumentException("El proveedor no existe");
        }
        if (!supplier.validate()) {
            throw new IllegalArgumentException("Los datos del proveedor no son válidos");
        }
    }

    public void deactivateSupplier(Supplier supplier) {
        accessManager.requirePermission(Role.MANAGE_SUPPLIERS);
        if (!suppliers.contains(supplier)) {
            throw new IllegalArgumentException("El proveedor no existe");
        }
        supplier.deactivate();
    }

    public void reactivateSupplier(Supplier supplier) {
        accessManager.requirePermission(Role.MANAGE_SUPPLIERS);
        if (!suppliers.contains(supplier)) {
            throw new IllegalArgumentException("El proveedor no existe");
        }
        supplier.activate();
    }

    /**
     * Searches active suppliers by name or RUC. An empty text returns all of them.
     */
    public List<Supplier> searchSuppliers(String text) {
        String search = text == null ? "" : text.trim().toLowerCase();
        List<Supplier> result = new ArrayList<>();
        for (Supplier supplier : suppliers) {
            if (supplier.isActive() && (supplier.getName().toLowerCase().contains(search)
                    || supplier.getRuc().contains(search))) {
                result.add(supplier);
            }
        }
        return result;
    }

    /**
     * UC-15 includes UC-11: the stock is updated when the purchase is registered.
     */
    public void registerPurchase(Purchase purchase) {
        accessManager.requirePermission(Role.REGISTER_PURCHASE);
        if (purchase == null || purchase.getNumber() != 0 || !purchase.validate()) {
            throw new IllegalArgumentException("Los datos de la compra no son válidos");
        }
        checkInvoice(purchase.getSupplier(), purchase.getSupplierInvoiceNumber());
        purchase.calculateTotal();
        //the numbers are asked before anything changes
        int number = idGenerator.next("purchase", IdGenerator.highest(purchases, Purchase::getNumber));
        int detailId = idGenerator.reserve("purchaseDetail", highestDetailId(), purchase.getDetails().size());
        purchase.setDateTime(LocalDateTime.now());
        inventory.registerPurchaseMovements(purchase);
        for (PurchaseDetail detail : purchase.getDetails()) {
            detail.setId(detailId);
            detailId++;
        }
        purchase.setNumber(number);
        purchases.add(purchase);
    }

    /**
     * The same invoice of a supplier can not be registered twice, because the stock would be added
     * twice. The invoice number is optional (UC-15), so an empty one is not checked.
     *
     * @throws IllegalArgumentException if there is a purchase with that supplier and invoice
     */
    public void checkInvoice(Supplier supplier, String invoiceNumber) {
        String invoice = invoiceNumber == null ? "" : invoiceNumber.trim();
        if (invoice.isEmpty()) {
            return;
        }
        for (Purchase purchase : purchases) {
            if (purchase.getSupplier().getRuc().equals(supplier.getRuc())
                    && purchase.getSupplierInvoiceNumber().equalsIgnoreCase(invoice)) {
                throw new IllegalArgumentException(String.format("La factura %s de %s ya se registró en la compra "
                        + "Nº %04d.", invoice, supplier.getName(), purchase.getNumber()));
            }
        }
    }

    private int highestDetailId() {
        int highest = 0;
        for (Purchase purchase : purchases) {
            highest = Math.max(highest, IdGenerator.highest(purchase.getDetails(), PurchaseDetail::getId));
        }
        return highest;
    }

    /**
     * Every date that is null is not used.
     */
    public List<Purchase> getPurchases(LocalDate start, LocalDate end) {
        List<Purchase> result = new ArrayList<>();
        for (Purchase purchase : purchases) {
            LocalDate date = purchase.getDateTime().toLocalDate();
            if ((start == null || !date.isBefore(start)) && (end == null || !date.isAfter(end))) {
                result.add(purchase);
            }
        }
        return result;
    }

    /**
     * History of purchases, the newest first.
     *
     * @param supplier null for all the suppliers
     * @param invoiceText part of the invoice number, or an empty text
     */
    public List<Purchase> searchPurchases(LocalDate start, LocalDate end, Supplier supplier, String invoiceText) {
        accessManager.requirePermission(Role.REGISTER_PURCHASE);
        if (start != null && end != null && start.isAfter(end)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final");
        }
        String invoice = invoiceText == null ? "" : invoiceText.trim().toLowerCase();
        List<Purchase> result = new ArrayList<>();
        for (Purchase purchase : getPurchases(start, end)) {
            if ((supplier == null || purchase.getSupplier() == supplier)
                    && purchase.getSupplierInvoiceNumber().toLowerCase().contains(invoice)) {
                result.add(0, purchase);
            }
        }
        return result;
    }

    /**
     * Replaces the suppliers and purchases with the ones read from the data files.
     */
    public void restoreData(List<Supplier> savedSuppliers, List<Purchase> savedPurchases) {
        suppliers = new ArrayList<>(savedSuppliers);
        purchases = new ArrayList<>(savedPurchases);
    }

    /**
     * @return all the suppliers, active and inactive (needed to save them in a file)
     */
    public List<Supplier> getAllSuppliers() {
        return Collections.unmodifiableList(suppliers);
    }

    /**
     * @throws NoSuchElementException if no supplier has that RUC
     */
    public Supplier findByRuc(String ruc) {
        for (Supplier supplier : suppliers) {
            if (hasRuc(supplier, ruc)) {
                return supplier;
            }
        }
        throw new NoSuchElementException("No existe el proveedor con RUC " + ruc + ".");
    }

    private boolean isRegistered(String ruc) {
        for (Supplier supplier : suppliers) {
            if (hasRuc(supplier, ruc)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasRuc(Supplier supplier, String ruc) {
        return ruc != null && supplier.getRuc().equals(ruc.trim());
    }
}
