package exception;

/**
 * Thrown when user input fails validation (invalid CGPA, email, date, time range, etc.).
 */
public class InvalidInputException extends PlacementException {
    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
