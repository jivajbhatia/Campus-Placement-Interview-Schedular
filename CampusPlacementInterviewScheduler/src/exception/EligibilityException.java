package exception;

/**
 * Thrown when a student does not satisfy eligibility criteria (CGPA, placement status,
 * or required skills) for a job role or interview.
 */
public class EligibilityException extends PlacementException {
    private static final long serialVersionUID = 1L;

    public EligibilityException(String message) {
        super(message);
    }
}
