package model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Represents a time slot offered by an interview panel.
 * Implements Schedulable for overlap checking and Comparable for chronological ordering.
 */
public class InterviewSlot implements Identifiable, Schedulable, Comparable<InterviewSlot> {
    private int slotId;
    private int panelId;
    private String panelName;
    private String companyName;
    private int companyId;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private boolean booked;

    public InterviewSlot() {
    }

    public InterviewSlot(int slotId, int panelId, LocalDate slotDate,
                         LocalTime startTime, LocalTime endTime, boolean booked) {
        this.slotId = slotId;
        this.panelId = panelId;
        this.slotDate = slotDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.booked = booked;
    }

    public InterviewSlot(int panelId, LocalDate slotDate, LocalTime startTime, LocalTime endTime) {
        this(0, panelId, slotDate, startTime, endTime, false);
    }

    @Override
    public int getId() {
        return slotId;
    }

    public int getSlotId() {
        return slotId;
    }

    public void setSlotId(int slotId) {
        this.slotId = slotId;
    }

    public int getPanelId() {
        return panelId;
    }

    public void setPanelId(int panelId) {
        this.panelId = panelId;
    }

    public String getPanelName() {
        return panelName;
    }

    public void setPanelName(String panelName) {
        this.panelName = panelName;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public int getCompanyId() {
        return companyId;
    }

    public void setCompanyId(int companyId) {
        this.companyId = companyId;
    }

    public LocalDate getSlotDate() {
        return slotDate;
    }

    public void setSlotDate(LocalDate slotDate) {
        this.slotDate = slotDate;
    }

    @Override
    public LocalDate getScheduleDate() {
        return slotDate;
    }

    @Override
    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    @Override
    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public boolean isBooked() {
        return booked;
    }

    public void setBooked(boolean booked) {
        this.booked = booked;
    }

    @Override
    public int compareTo(InterviewSlot other) {
        int dateCmp = this.slotDate.compareTo(other.slotDate);
        if (dateCmp != 0) {
            return dateCmp;
        }
        return this.startTime.compareTo(other.startTime);
    }

    @Override
    public String toString() {
        String panelLabel = panelName != null ? (companyName + " / " + panelName) : ("Panel#" + panelId);
        return String.format("Slot ID: %-3d | Panel: %-34s | Date: %s | Time: %s - %s | Status: %s",
                slotId, panelLabel, slotDate, startTime, endTime, booked ? "BOOKED" : "AVAILABLE");
    }
}
