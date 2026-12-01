package model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Contract for any entity that occupies a calendar date and time window.
 * Demonstrates interfaces and default methods for overlap checking.
 */
public interface Schedulable {
    LocalDate getScheduleDate();
    LocalTime getStartTime();
    LocalTime getEndTime();

    /**
     * Checks whether this time window overlaps with another schedulable item.
     * Two intervals [s1, e1) and [s2, e2) on the same date overlap if s1 < e2 && s2 < e1.
     */
    default boolean overlapsWith(Schedulable other) {
        if (other == null || this.getScheduleDate() == null || other.getScheduleDate() == null) {
            return false;
        }
        if (!this.getScheduleDate().equals(other.getScheduleDate())) {
            return false;
        }
        return this.getStartTime().isBefore(other.getEndTime())
                && other.getStartTime().isBefore(this.getEndTime());
    }
}
