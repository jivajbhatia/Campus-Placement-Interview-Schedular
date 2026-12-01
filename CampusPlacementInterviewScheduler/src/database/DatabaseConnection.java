package database;

import exception.DatabaseException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages JDBC connections to the MySQL relational database.
 */
public class DatabaseConnection {
    private static final DatabaseConfig CONFIG = new DatabaseConfig();
    private static boolean driverLoaded = false;

    private DatabaseConnection() {
    }

    private static synchronized void loadDriver() throws DatabaseException {
        if (!driverLoaded) {
            try {
                Class.forName(CONFIG.getDriver());
                driverLoaded = true;
            } catch (ClassNotFoundException e) {
                throw new DatabaseException(
                        "MySQL JDBC Driver not found (" + CONFIG.getDriver()
                                + "). Ensure mysql-connector-j JAR is on the project classpath.",
                        e);
            }
        }
    }

    /**
     * Opens and returns a fresh JDBC Connection.
     * Callers should close it using try-with-resources.
     */
    public static Connection getConnection() throws DatabaseException {
        loadDriver();
        try {
            return DriverManager.getConnection(
                    CONFIG.getUrl(),
                    CONFIG.getUsername(),
                    CONFIG.getPassword());
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Unable to connect to MySQL database at " + CONFIG.getUrl()
                            + ". Check that MySQL is running and campus_placement_db exists.",
                    e);
        }
    }

    /**
     * Verifies database connectivity on application startup.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (DatabaseException | SQLException e) {
            return false;
        }
    }
}
