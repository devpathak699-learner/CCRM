package edu.ccrm.io;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface BackupService {
    /** Copies every file under {@code sourceDirectory} into a new timestamped folder and returns that folder. */
    Path createBackup(String sourceDirectory, String backupBaseDirectory) throws IOException;

    /** Lists existing backups, newest first. Returns an empty list if the backup folder does not exist yet. */
    List<BackupInfo> listBackups(String backupBaseDirectory) throws IOException;

    /** Copies the files of a backup back into {@code targetDirectory}, overwriting files with the same name. */
    void restoreBackup(Path backupDirectory, String targetDirectory) throws IOException;
}
