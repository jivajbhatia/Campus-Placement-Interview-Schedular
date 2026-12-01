package service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import utility.FileStorageUtil;

/**
 * Asynchronous background worker that writes the complete placement summary report
 * to disk and creates a byte-level backup without blocking the console menu.
 */
public class AsyncReportExporter implements Runnable {
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final String reportContent;
    private String lastExportedPath;
    private String lastBackupPath;
    private String lastError;
    private boolean completed;

    public AsyncReportExporter(String reportContent) {
        this.reportContent = reportContent;
    }

    public synchronized boolean isCompleted() {
        return completed;
    }

    public synchronized String getLastExportedPath() {
        return lastExportedPath;
    }

    public synchronized String getLastBackupPath() {
        return lastBackupPath;
    }

    public synchronized String getLastError() {
        return lastError;
    }

    @Override
    public void run() {
        String stamp = LocalDateTime.now().format(FILE_TS);
        String fileName = "placement_report_" + stamp + ".txt";
        String backupName = "placement_report_" + stamp + ".bak";

        try {
            String path = FileStorageUtil.writeReportFile(fileName, reportContent);
            String backup = FileStorageUtil.backupReportBytes(path, backupName);
            synchronized (this) {
                this.lastExportedPath = path;
                this.lastBackupPath = backup;
                this.completed = true;
            }
        } catch (IOException e) {
            synchronized (this) {
                this.lastError = e.getMessage();
                this.completed = true;
            }
        }
    }
}
