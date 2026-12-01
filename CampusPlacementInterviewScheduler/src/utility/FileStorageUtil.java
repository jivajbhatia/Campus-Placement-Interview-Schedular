package utility;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * File handling utility demonstrating FileReader, FileWriter,
 * FileInputStream, FileOutputStream, and try-with-resources.
 */
public class FileStorageUtil {
    private static final String REPORTS_DIR = "reports";

    private FileStorageUtil() {
    }

    private static void ensureReportsDir() {
        File dir = new File(REPORTS_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    /**
     * Writes a formatted text report to the reports/ directory using FileWriter.
     */
    public static String writeReportFile(String fileName, String content) throws IOException {
        ensureReportsDir();
        File file = new File(REPORTS_DIR, fileName);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(content);
        }
        return file.getPath();
    }

    /**
     * Appends a single log line (e.g., notification event) using FileWriter in append mode.
     */
    public static synchronized void appendLogLine(String fileName, String line) throws IOException {
        ensureReportsDir();
        File file = new File(REPORTS_DIR, fileName);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, true))) {
            writer.write(line);
            writer.newLine();
        }
    }

    /**
     * Reads a text report or log file back from disk using FileReader.
     */
    public static String readTextFile(String filePath) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append(System.lineSeparator());
            }
        }
        return sb.toString();
    }

    /**
     * Creates a byte-level backup copy of a report file using FileInputStream and FileOutputStream.
     */
    public static String backupReportBytes(String sourcePath, String backupFileName) throws IOException {
        ensureReportsDir();
        File dest = new File(REPORTS_DIR, backupFileName);
        byte[] buffer = new byte[4096];
        try (FileInputStream fis = new FileInputStream(sourcePath);
             FileOutputStream fos = new FileOutputStream(dest)) {
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
        }
        return dest.getPath();
    }

    /**
     * Writes a UTF-8 snapshot summary directly using FileOutputStream.
     */
    public static String writeBinarySnapshot(String fileName, String content) throws IOException {
        ensureReportsDir();
        File dest = new File(REPORTS_DIR, fileName);
        try (FileOutputStream fos = new FileOutputStream(dest)) {
            fos.write(content.getBytes(StandardCharsets.UTF_8));
        }
        return dest.getPath();
    }
}
