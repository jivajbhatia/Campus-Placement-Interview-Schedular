package database;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Loads database configuration from config/db.properties using FileInputStream.
 * Falls back to safe local defaults if the file is not found.
 */
public class DatabaseConfig {
    private static final String CONFIG_PATH = "config/db.properties";

    private static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/campus_placement_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private final String driver;
    private final String url;
    private final String username;
    private final String password;

    public DatabaseConfig() {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(CONFIG_PATH)) {
            props.load(fis);
        } catch (IOException ignored) {
            // Fall back to default local MySQL properties when config file is unavailable
        }

        this.driver = props.getProperty("db.driver", DEFAULT_DRIVER).trim();
        this.url = props.getProperty("db.url", DEFAULT_URL).trim();
        this.username = props.getProperty("db.username", DEFAULT_USER).trim();
        this.password = props.getProperty("db.password", DEFAULT_PASSWORD);
    }

    public String getDriver() {
        return driver;
    }

    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}
