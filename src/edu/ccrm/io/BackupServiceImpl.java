package edu.ccrm.io;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class BackupServiceImpl implements BackupService {

    private static final String PREFIX = "backup_";

    @Override
    public Path createBackup(String sourceDirectory, String backupBaseDirectory) throws IOException {
        Path source = Paths.get(sourceDirectory);
        if (!Files.isDirectory(source)) {
            throw new IOException("data folder not found: " + source.toAbsolutePath()
                    + " (run the program from the project root folder)");
        }

        // Create a timestamped folder for the backup
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path backupDirectory = Paths.get(backupBaseDirectory, PREFIX + timestamp);
        Files.createDirectories(backupDirectory);

        // Copy files from sourceDirectory to the backupDirectory
        try (Stream<Path> paths = Files.walk(source)) {
            paths.filter(Files::isRegularFile)
                 .forEach(sourcePath -> {
                     try {
                         Path destinationPath = backupDirectory.resolve(source.relativize(sourcePath));
                         Files.createDirectories(destinationPath.getParent());
                         Files.copy(sourcePath, destinationPath, StandardCopyOption.REPLACE_EXISTING);
                     } catch (IOException e) {
                         System.err.println("Error copying file " + sourcePath + ": " + e.getMessage());
                     }
                 });
        }
        System.out.println("Backup created at: " + backupDirectory.toAbsolutePath());
        return backupDirectory;
    }

    @Override
    public List<BackupInfo> listBackups(String backupBaseDirectory) throws IOException {
        Path base = Paths.get(backupBaseDirectory);
        List<BackupInfo> result = new ArrayList<>();
        if (!Files.isDirectory(base)) {
            return result;
        }
        try (DirectoryStream<Path> dirs = Files.newDirectoryStream(base, PREFIX + "*")) {
            for (Path dir : dirs) {
                if (!Files.isDirectory(dir)) {
                    continue;
                }
                BasicFileAttributes attrs = Files.readAttributes(dir, BasicFileAttributes.class);
                LocalDateTime created = LocalDateTime.ofInstant(attrs.creationTime().toInstant(), ZoneId.systemDefault());
                List<Path> files;
                try (Stream<Path> walk = Files.walk(dir)) {
                    files = walk.filter(Files::isRegularFile).collect(Collectors.toList());
                }
                long bytes = 0;
                for (Path f : files) {
                    bytes += Files.size(f);
                }
                result.add(new BackupInfo(dir, created, files.size(), bytes));
            }
        }
        // Folder names embed the timestamp, so sorting by name is chronological.
        result.sort(Comparator.comparing(BackupInfo::getName).reversed());
        return result;
    }

    @Override
    public void restoreBackup(Path backupDirectory, String targetDirectory) throws IOException {
        if (!Files.isDirectory(backupDirectory)) {
            throw new IOException("backup folder not found: " + backupDirectory.toAbsolutePath());
        }
        Path target = Paths.get(targetDirectory);
        Files.createDirectories(target);
        try (Stream<Path> paths = Files.walk(backupDirectory)) {
            paths.filter(Files::isRegularFile).forEach(sourcePath -> {
                try {
                    Path destination = target.resolve(backupDirectory.relativize(sourcePath));
                    Files.createDirectories(destination.getParent());
                    Files.copy(sourcePath, destination, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }
}
