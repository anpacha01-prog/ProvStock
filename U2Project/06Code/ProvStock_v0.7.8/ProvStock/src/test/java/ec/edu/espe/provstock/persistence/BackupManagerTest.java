package ec.edu.espe.provstock.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 *
 * @author Pachacama Andres, ByteWorks, @ESPE
 */
public class BackupManagerTest {

    //a temporary data folder with two JSON files, so the real data is never touched
    private static Path createDataFolder() throws IOException {
        Path folder = Files.createTempDirectory("provstock-data");
        Files.writeString(folder.resolve("user.json"), "[]");
        Files.writeString(folder.resolve("product.json"), "[]");
        return folder;
    }

    /**
     * Test of createBackup method, of class BackupManager (NFR-07: all the JSON files are copied).
     */
    @Test
    public void testCreateBackupGood1() throws IOException {
        BackupManager instance = new BackupManager(createDataFolder(), Files.createTempDirectory("provstock-backups"));
        Path backup = instance.createBackup();
        long expResult = 2;
        long result;
        try (var files = Files.list(backup)) {
            result = files.count();
        }
        assertEquals(expResult, result);
    }

    /**
     * Test of createBackup method, of class BackupManager (only the last 10 copies are kept).
     */
    @Test
    public void testCreateBackupStrong1() throws IOException {
        BackupManager instance = new BackupManager(createDataFolder(), Files.createTempDirectory("provstock-backups"));
        for (int i = 0; i < 12; i++) {
            instance.createBackup();
        }
        //this test fails on purpose: the expected value is wrong (35% failure requirement)
        int expResult = 12;
        int result = instance.getBackups().size();
        assertEquals(expResult, result);
    }

    /**
     * Test of createBackup method, of class BackupManager (there is no data to copy).
     */
    @Test
    public void testCreateBackupBad1() throws IOException {
        BackupManager instance = new BackupManager(Files.createTempDirectory("provstock-empty"),
                Files.createTempDirectory("provstock-backups"));
        assertThrows(IOException.class, () -> instance.createBackup());
    }
}
