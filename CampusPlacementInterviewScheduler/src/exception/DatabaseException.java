package exception;

/**
 * Thrown when a database operation fails or JDBC cannot connect.
 */
public class DatabaseException extends PlacementException {
    private static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
