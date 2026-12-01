package utility;

import java.util.Comparator;
import model.Interview;

/**
 * Custom Comparator implementations for sorting interview schedules
 * by date/time, company name, and student name.
 */
public class InterviewComparators {

    private InterviewComparators() {
    }

    /**
     * Sorts interviews chronologically by slot date and start time.
     */
    public static final Comparator<Interview> BY_DATE_TIME = (a, b) -> {
        if (a.getSlotDate() == null && b.getSlotDate() == null) {
            return Integer.compare(a.getInterviewId(), b.getInterviewId());
        }
        if (a.getSlotDate() == null) {
            return 1;
        }
        if (b.getSlotDate() == null) {
            return -1;
        }
        int dateCmp = a.getSlotDate().compareTo(b.getSlotDate());
        if (dateCmp != 0) {
            return dateCmp;
        }
        if (a.getStartTime() == null || b.getStartTime() == null) {
            return 0;
        }
        return a.getStartTime().compareTo(b.getStartTime());
    };

    /**
     * Sorts interviews alphabetically by company name, then by date and time.
     */
    public static final Comparator<Interview> BY_COMPANY_NAME =
            Comparator.comparing(
                    (Interview i) -> i.getCompanyName() == null ? "" : i.getCompanyName(),
                    String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(BY_DATE_TIME);

    /**
     * Sorts interviews alphabetically by student name, then by date and time.
     */
    public static final Comparator<Interview> BY_STUDENT_NAME =
            Comparator.comparing(
                    (Interview i) -> i.getStudentName() == null ? "" : i.getStudentName(),
                    String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(BY_DATE_TIME);
}
