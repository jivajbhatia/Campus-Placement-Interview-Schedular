package exception;

/**
 * Base custom checked exception for the Campus Placement Interview Scheduler.
 */
public class PlacementException extends Exception {
    private static final long serialVersionUID = 1L;

    public PlacementException(String message) {
        super(message);
    }

    public PlacementException(String message, Throwable cause) {
        super(message, cause);
    }
}
