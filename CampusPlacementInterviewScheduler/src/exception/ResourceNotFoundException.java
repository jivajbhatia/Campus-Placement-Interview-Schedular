package exception;

/**
 * Thrown when a requested entity ID does not exist in the database.
 */
public class ResourceNotFoundException extends PlacementException {
    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
