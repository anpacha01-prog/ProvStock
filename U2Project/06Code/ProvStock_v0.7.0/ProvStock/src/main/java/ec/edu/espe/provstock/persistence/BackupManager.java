package ec.edu.espe.provstock.persistence;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * Backup copies of the JSON database (NFR-07, Acta Nº 01 observation 2).
 * Every copy is a folder backups/aaaaMMdd_HHmmss with all the JSON files of the "data"
 * folder. Only the last 10 copies are kept, so the folder does not grow forever.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public class BackupManager {

    public static final String BACKUP_FOLDER = "backups";
    public static final int MAXIMUM_BACKUPS = 10;

    private static final DateTimeFormatter FOLDER_NAME = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final Path dataFolder;
    private final Path backupFolder;

    public BackupManager() {
        this(Paths.get(FileManager.DATA_FOLDER), Paths.get(BACKUP_FOLDER));
    }

    /**
     * The folders can be changed, so the class can be tested without touching the real data.
     */
    public BackupManager(Path dataFolder, Path backupFolder) {
        this.dataFolder = dataFolder;
        this.backupFolder = backupFolder;
    }

    /**
     * Copies every JSON file of the data folder to a new folder and deletes the oldest
     * copies when there are more than 10.
     *
     * @return the folder of the new copy
     * @throws IOException if there is no data to copy or a file can not be copied
     */
    public Path createBackup() throws IOException {
        List<Path> files = getDataFiles();
        if (files.isEmpty()) {
            throw new IOException("No hay datos para respaldar en la carpeta \"" + dataFolder + "\"");
        }
        Path target = newBackupFolder();
        Files.createDirectories(target);
        for (Path file : files) {
            Files.copy(file, target.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        }
        deleteOldBackups();
        return target;
    }

    /**
     * @return the backup folders, from the oldest to the newest
     */
    public List<Path> getBackups() throws IOException {
        List<Path> backups = new ArrayList<>();
        if (!Files.isDirectory(backupFolder)) {
            return backups;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(backupFolder)) {
            for (Path path : stream) {
                if (Files.isDirectory(path)) {
                    backups.add(path);
                }
            }
        }
        //the names start with the date and time, so the alphabetical order is the order in time
        Collections.sort(backups);
        return backups;
    }

    private List<Path> getDataFiles() throws IOException {
        List<Path> files = new ArrayList<>();
        if (!Files.isDirectory(dataFolder)) {
            return files;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dataFolder, "*.json")) {
            for (Path file : stream) {
                files.add(file);
            }
        }
        return files;
    }

    /**
     * Two copies in the same second get a counter with two digits (_02, _03...), so a copy
     * never replaces another one and the alphabetical order is still the order in time.
     */
    private Path newBackupFolder() {
        String name = LocalDateTime.now().format(FOLDER_NAME);
        Path folder = backupFolder.resolve(name);
        int counter = 2;
        while (Files.exists(folder)) {
            folder = backupFolder.resolve(String.format("%s_%02d", name, counter));
            counter++;
        }
        return folder;
    }

    private void deleteOldBackups() throws IOException {
        List<Path> backups = getBackups();
        for (int i = 0; i < backups.size() - MAXIMUM_BACKUPS; i++) {
            deleteFolder(backups.get(i));
        }
    }

    private static void deleteFolder(Path folder) throws IOException {
        List<Path> paths = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(folder)) {
            walk.forEach(paths::add);
        }
        //the files first, then the folder
        Collections.reverse(paths);
        for (Path path : paths) {
            Files.delete(path);
        }
    }
}
