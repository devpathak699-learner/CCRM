package edu.ccrm.config;

public class AppConfig {
    private static AppConfig instance;
    private String dataFolderPath;
    private String backupFolderPath;

    private AppConfig() {
        // Paths are relative to the folder the program is started from (the project root).
        this.dataFolderPath = "data";
        this.backupFolderPath = "backups";
    }

    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    public String getDataFolderPath() {
        return dataFolderPath;
    }

    public void setDataFolderPath(String dataFolderPath) {
        this.dataFolderPath = dataFolderPath;
    }

    public String getBackupFolderPath() {
        return backupFolderPath;
    }

    public void setBackupFolderPath(String backupFolderPath) {
        this.backupFolderPath = backupFolderPath;
    }
}
