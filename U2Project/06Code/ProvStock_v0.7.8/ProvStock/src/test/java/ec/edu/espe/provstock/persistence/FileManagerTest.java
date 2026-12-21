package ec.edu.espe.provstock.persistence;

import com.google.gson.JsonElement;
import ec.edu.espe.provstock.controller.AccessManager;
import ec.edu.espe.provstock.controller.CustomerManager;
import ec.edu.espe.provstock.controller.Inventory;
import ec.edu.espe.provstock.controller.ProductCatalog;
import ec.edu.espe.provstock.controller.PurchasingManager;
import ec.edu.espe.provstock.controller.SalesManager;
import ec.edu.espe.provstock.controller.StockMonitor;
import ec.edu.espe.provstock.model.Customer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests of FileManager.runAndSave(): the change is saved, or it is undone (Unit 2 inspection, item 9.2).
 *
 * @author Pachacama Andres, ByteWorks, @ESPE
 */
public class FileManagerTest {

    private final AccessManager accessManager = new AccessManager();
    private final ProductCatalog catalog = new ProductCatalog(accessManager);
    private final Inventory inventory = new Inventory(new StockMonitor(catalog), catalog);
    private final CustomerManager customerManager = new CustomerManager(accessManager);
    private final SalesManager salesManager = new SalesManager(inventory, customerManager, accessManager);
    private final PurchasingManager purchasingManager = new PurchasingManager(inventory, accessManager);

    /**
     * The JSON files of a folder, which can fail like a database without connection.
     */
    private static class StoreWithoutConnection extends JsonFileStore {

        private boolean connected = true;

        StoreWithoutConnection(Path folder) {
            super(folder);
        }

        @Override
        public void write(String name, JsonElement data) throws IOException {
            if (!connected) {
                throw new IOException("sin conexión");
            }
            super.write(name, data);
        }
    }

    private FileManager createFileManager(Path folder) {
        accessManager.login("owner", AccessManager.DEFAULT_OWNER_PASSWORD);
        return new FileManager(accessManager, customerManager, catalog, inventory, salesManager, purchasingManager,
                new JsonFileStore(folder));
    }

    private Customer createCustomer() {
        return new Customer(0, Customer.CEDULA, "1712345675", "Juan Pérez", "", "", "");
    }

    /**
     * Test of runAndSave method, of class FileManager: the change is saved.
     */
    @Test
    public void testRunAndSaveGood1(@TempDir Path folder) {
        FileManager instance = createFileManager(folder);
        instance.runAndSave(() -> customerManager.registerCustomer(createCustomer()));
        instance.loadAll();
        assertTrue(customerManager.isRegistered("1712345675"));
    }

    /**
     * Test of runAndSave method: if the database fails there is an exception and the customer is
     * not in memory either.
     */
    @Test
    public void testRunAndSaveBad1(@TempDir Path folder) {
        FileManager instance = createFileManager(folder.resolve("backup"));
        StoreWithoutConnection database = new StoreWithoutConnection(folder.resolve("database"));
        instance.useDatabase(database);
        instance.saveAll();
        int[] restored = new int[1];
        instance.setRestoreAction(() -> restored[0]++);

        database.connected = false;
        assertThrows(UncheckedIOException.class,
                () -> instance.runAndSave(() -> customerManager.registerCustomer(createCustomer())));

        assertFalse(customerManager.isRegistered("1712345675"));
        assertEquals(1, restored[0]);
    }

    /**
     * Test of runAndSave method: with invalid data the rule of the controller is the one shown.
     */
    @Test
    public void testRunAndSaveBad2(@TempDir Path folder) {
        FileManager instance = createFileManager(folder);
        Customer customer = new Customer(0, Customer.CEDULA, "123", "Juan Pérez", "", "", "");
        assertThrows(IllegalArgumentException.class,
                () -> instance.runAndSave(() -> customerManager.registerCustomer(customer)));
    }

    /**
     * Test of the numbers given by IdGenerator: they come from the sequence, not from the
     * quantity of records.
     */
    @Test
    public void testIdGeneratorStrong1(@TempDir Path folder) {
        FileManager instance = createFileManager(folder);
        customerManager.setIdGenerator((sequence, highestUsed, count) -> 40);
        Customer customer = createCustomer();
        instance.runAndSave(() -> customerManager.registerCustomer(customer));
        assertEquals(40, customer.getId());
    }
}
