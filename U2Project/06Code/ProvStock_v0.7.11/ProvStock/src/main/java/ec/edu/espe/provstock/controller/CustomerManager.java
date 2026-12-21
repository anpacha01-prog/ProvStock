package ec.edu.espe.provstock.controller;

import ec.edu.espe.provstock.model.Customer;
import ec.edu.espe.provstock.model.Role;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Registers, updates, searches and deactivates customers (UC-05). (RF02)
 * The operations that change data check the permission of the logged-in user (Table 11, D6).
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class CustomerManager {

    private List<Customer> customers;

    //directed association to AccessManager to check the permissions (note N8, D6)
    private final AccessManager accessManager;
    private IdGenerator idGenerator = IdGenerator.IN_MEMORY;

    public CustomerManager(AccessManager accessManager) {
        this.accessManager = accessManager;
        customers = new ArrayList<>();
        //FR-02.6: the "Consumidor Final" always exists
        customers.add(new Customer(1, Customer.RUC, Customer.FINAL_CONSUMER_ID, "CONSUMIDOR FINAL",
                "", "", ""));
    }

    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    /**
     * @throws IllegalArgumentException if the data is not valid or the identification already exists (BR-08)
     * @throws SecurityException if the user can not manage customers
     */
    public void registerCustomer(Customer customer) {
        accessManager.requirePermission(Role.MANAGE_CUSTOMERS);
        if (customer == null) {
            throw new IllegalArgumentException("Los datos del cliente no son válidos");
        }
        String error = customer.findDataError();
        if (!error.isEmpty()) {
            throw new IllegalArgumentException(error);
        }
        if (isRegistered(customer.getIdentificationNumber())) {
            boolean active = findByIdentification(customer.getIdentificationNumber()).isActive();
            throw new IllegalArgumentException("Ya existe un cliente con la identificación "
                    + customer.getIdentificationNumber() + (active ? "." : ", pero está inactivo: el propietario puede "
                    + "buscarlo con \"Incluir inactivos\" y usar Reactivar."));
        }
        customer.setId(idGenerator.next("customer", IdGenerator.highest(customers, Customer::getId)));
        customers.add(customer);
    }

    public void updateCustomer(Customer customer) {
        accessManager.requirePermission(Role.MANAGE_CUSTOMERS);
        if (!customers.contains(customer)) {
            throw new IllegalArgumentException("El cliente no existe");
        }
        if (!customer.validate()) {
            throw new IllegalArgumentException("Los datos del cliente no son válidos");
        }
    }

    /**
     * Only the owner can deactivate customers (permission DEACTIVATE_CUSTOMERS).
     */
    public void deactivateCustomer(Customer customer) {
        accessManager.requirePermission(Role.DEACTIVATE_CUSTOMERS);
        if (!customers.contains(customer)) {
            throw new IllegalArgumentException("El cliente no existe");
        }
        customer.deactivate();
    }

    /**
     * Only the owner can reactivate customers, the same as deactivate them.
     */
    public void reactivateCustomer(Customer customer) {
        accessManager.requirePermission(Role.DEACTIVATE_CUSTOMERS);
        if (!customers.contains(customer)) {
            throw new IllegalArgumentException("El cliente no existe");
        }
        customer.activate();
    }

    /**
     * @throws NoSuchElementException if no customer has that identification number
     */
    public Customer findByIdentification(String number) {
        for (Customer customer : customers) {
            if (hasIdentification(customer, number)) {
                return customer;
            }
        }
        throw new NoSuchElementException("No existe el cliente " + number + ".");
    }

    public boolean isRegistered(String number) {
        for (Customer customer : customers) {
            if (hasIdentification(customer, number)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasIdentification(Customer customer, String number) {
        return number != null && customer.getIdentificationNumber().equalsIgnoreCase(number.trim());
    }

    /**
     * Searches active customers whose name contains the text. An empty text returns all of them.
     */
    public List<Customer> searchByName(String text) {
        String search = text == null ? "" : text.trim().toLowerCase();
        List<Customer> result = new ArrayList<>();
        for (Customer customer : customers) {
            if (customer.isActive() && customer.getName().toLowerCase().contains(search)) {
                result.add(customer);
            }
        }
        return result;
    }

    /**
     * Replaces the customers with the ones read from the data files.
     * The "Consumidor Final" is added again if the file did not have it (FR-02.6).
     */
    public void restoreCustomers(List<Customer> savedCustomers) {
        customers = new ArrayList<>(savedCustomers);
        if (!isRegistered(Customer.FINAL_CONSUMER_ID)) {
            customers.add(0, new Customer(IdGenerator.highest(customers, Customer::getId) + 1, Customer.RUC,
                    Customer.FINAL_CONSUMER_ID, "CONSUMIDOR FINAL", "", "", ""));
        }
    }

    /**
     * @return all the customers, active and inactive (needed to save them in a file)
     */
    public List<Customer> getAllCustomers() {
        return Collections.unmodifiableList(customers);
    }

    public Customer getFinalConsumer() {
        return findByIdentification(Customer.FINAL_CONSUMER_ID);
    }
}
