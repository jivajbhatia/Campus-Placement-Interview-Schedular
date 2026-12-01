package exception;

/**
 * Thrown when attempting to insert a record that violates uniqueness rules
 * (e.g., duplicate roll number, email, company name, or duplicate job application).
 */
public class DuplicateRecordException extends PlacementException {
    private static final long serialVersionUID = 1L;

    public DuplicateRecordException(String message) {
        super(message);
    }
}
