package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.Product;
import ec.edu.espe.provstock.model.Role;
import ec.edu.espe.provstock.model.Sale;
import ec.edu.espe.provstock.model.SaleDetail;
import ec.edu.espe.provstock.model.SaleFilter;
import ec.edu.espe.provstock.model.SalesSummary;
import ec.edu.espe.provstock.model.Settings;
import ec.edu.espe.provstock.model.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Registers and voids sales, keeps the VAT rate and offers the sales history
 * (UC-08 to UC-10, UC-16). (RF04, RF07)
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class SalesManager {

    private List<Sale> sales;
    private Settings settings = new Settings();
    private IdGenerator idGenerator = IdGenerator.IN_MEMORY;

    //directed associations to other control classes (note N8 of the UML Design Specification)
    private final Inventory inventory;
    private final CustomerManager customerManager;
    private final AccessManager accessManager;

    public SalesManager(Inventory inventory, CustomerManager customerManager, AccessManager accessManager) {
        this.sales = new ArrayList<>();
        this.inventory = inventory;
        this.customerManager = customerManager;
        this.accessManager = accessManager;
    }

    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    /**
     * If the customer is null, the sale is for the "Consumidor Final".
     */
    public Sale createSale(Customer customer) {
        accessManager.requirePermission(Role.REGISTER_SALE);
        if (customer == null) {
            customer = customerManager.getFinalConsumer();
        }
        if (!customer.isActive()) {
            throw new IllegalArgumentException("El cliente está inactivo");
        }
        return new Sale(customer, accessManager.getCurrentUser(), settings.getVatRate());
    }

    /**
     * UC-08 includes UC-11: the stock is updated when the sale is registered.
     */
    public void registerSale(Sale sale) {
        accessManager.requirePermission(Role.REGISTER_SALE);
        if (sale == null || sale.getNumber() != 0 || !sale.validate()) {
            throw new IllegalArgumentException("Los datos de la venta no son válidos");
        }
        checkProductsAvailable(sale);
        sale.calculateTotal();
        sale.setDateTime(LocalDateTime.now());
        //the numbers are asked before anything changes; the sale keeps its number only after Inventory
        //accepted it, so a sale that could not be registered can be corrected and confirmed again
        int number = idGenerator.next("sale", highestSaleNumber());
        int detailId = idGenerator.reserve("saleDetail", highestDetailId(), sale.getDetails().size());
        inventory.registerSaleMovements(sale);
        for (SaleDetail detail : sale.getDetails()) {
            detail.setId(detailId);
            detail.setUnitCost(detail.getProduct().getPurchaseCost());
            detailId++;
        }
        sale.setNumber(number);
        sales.add(sale);
    }

    private int highestSaleNumber() {
        return IdGenerator.highest(sales, Sale::getNumber);
    }

    private int highestDetailId() {
        int highest = 0;
        for (Sale sale : sales) {
            highest = Math.max(highest, IdGenerator.highest(sale.getDetails(), SaleDetail::getId));
        }
        return highest;
    }

    private void checkProductsAvailable(Sale sale) {
        for (SaleDetail detail : sale.getDetails()) {
            Product product = detail.getProduct();
            if (!product.isActive() || !product.hasStock(detail.getQuantity())) {
                throw new IllegalArgumentException("El producto " + product.getName()
                        + " está inactivo o no tiene stock suficiente");
            }
        }
    }

    /**
     * @return the number that the next sale should have (shown in the window of the sale). The final
     * number is given when the sale is registered: another computer can register one before
     */
    public int getNextSaleNumber() {
        return highestSaleNumber() + 1;
    }

    /**
     * UC-09 includes UC-11: the products return to the stock.
     * OI-06 (Acta Nº 01): the owner can void any sale; a salesperson can void only the
     * sales that he or she registered, and only on the same day.
     */
    public void voidSale(Sale sale, String reason) {
        if (sale == null || !sales.contains(sale)) {
            throw new IllegalArgumentException("La venta no existe");
        }
        checkCanVoid(sale);
        sale.voidSale(reason, accessManager.getCurrentUser());
        inventory.restoreSaleStock(sale);
    }

    /**
     * @return true if the logged-in user can void the sale (OI-06)
     */
    public boolean canVoid(Sale sale) {
        try {
            checkCanVoid(sale);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    /**
     * @throws SecurityException with the reason why the logged-in user can not void the sale
     */
    public void checkCanVoid(Sale sale) {
        if (accessManager.checkPermission(Role.VOID_SALE)) {
            return;
        }
        accessManager.requirePermission(Role.REGISTER_SALE);
        User user = accessManager.getCurrentUser();
        if (!sale.getRegisteredBy().getUsername().equalsIgnoreCase(user.getUsername())) {
            throw new SecurityException("Solo puede anular las ventas que usted registró");
        }
        if (!sale.getDateTime().toLocalDate().equals(LocalDate.now())) {
            throw new SecurityException("Solo puede anular las ventas de hoy; pida a la propietaria que anule esta venta");
        }
    }

    /**
     * OI-06: the sales that the logged-in user can void now and are not voided yet.
     */
    public List<Sale> getVoidableSales() {
        List<Sale> result = new ArrayList<>();
        for (Sale sale : sales) {
            if (!sale.isVoided() && canVoid(sale)) {
                result.add(sale);
            }
        }
        return result;
    }

    public Settings getSettings() {
        return settings;
    }

    public BigDecimal getVatRate() {
        return settings.getVatRate();
    }

    /**
     * The new rate is used only in the new sales; registered sales keep their own rate.
     */
    public void updateVatRate(BigDecimal newRate) {
        accessManager.requirePermission(Role.UPDATE_VAT_RATE);
        settings.setVatRate(newRate);
    }

    /**
     * CC-12, E10: the menu checks the rate with this method before it asks for confirmation.
     *
     * @throws IllegalArgumentException if the rate is not between 0 and 0.99
     */
    public void checkVatRate(BigDecimal rate) {
        Settings.checkVatRate(rate);
    }

    public List<Sale> getAllSales() {
        return Collections.unmodifiableList(sales);
    }

    /**
     * UC-16: the sales that pass every filter that was set (FR-07.2).
     */
    public List<Sale> filterSales(SaleFilter filter) {
        List<Sale> result = new ArrayList<>();
        for (Sale sale : sales) {
            if (filter.matches(sale)) {
                result.add(sale);
            }
        }
        return result;
    }

    /**
     * RF07: totals of the sales listed in the history (voided sales are not added).
     */
    public SalesSummary summarize(List<Sale> sales) {
        return new SalesSummary(sales);
    }

    /**
     * Replaces the sales and the settings (VAT rate) with the ones read from the data files.
     */
    public void restoreData(List<Sale> savedSales, Settings savedSettings) {
        sales = new ArrayList<>(savedSales);
        settings = savedSettings;
    }

    /**
     * @throws NoSuchElementException if there is no sale with that number
     */
    public Sale findSaleByNumber(int number) {
        for (Sale sale : sales) {
            if (sale.getNumber() == number) {
                return sale;
            }
        }
        throw new NoSuchElementException("No existe esa venta.");
    }
}
