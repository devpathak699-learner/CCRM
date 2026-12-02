package edu.ccrm.io;

import java.nio.file.Path;
import java.time.LocalDateTime;

/** Summary of one backup folder, gathered with NIO.2 file attributes. */
public final class BackupInfo {
    private final Path path;
    private final LocalDateTime created;
    private final int fileCount;
    private final long totalBytes;

    public BackupInfo(Path path, LocalDateTime created, int fileCount, long totalBytes) {
        this.path = path;
        this.created = created;
        this.fileCount = fileCount;
        this.totalBytes = totalBytes;
    }

    public Path getPath() {
        return path;
    }

    public String getName() {
        return path.getFileName().toString();
    }

    public LocalDateTime getCreated() {
        return created;
    }

    public int getFileCount() {
        return fileCount;
    }

    public long getTotalBytes() {
        return totalBytes;
    }
}
