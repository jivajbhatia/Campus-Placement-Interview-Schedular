package exception;

/**
 * Thrown when scheduling or rescheduling creates an overlapping time conflict
 * for a student or an interview panel.
 */
public class ScheduleConflictException extends PlacementException {
    private static final long serialVersionUID = 1L;

    public ScheduleConflictException(String message) {
        super(message);
    }
}
